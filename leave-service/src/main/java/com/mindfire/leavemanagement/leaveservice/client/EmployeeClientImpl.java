package com.mindfire.leavemanagement.leaveservice.client;

import com.mindfire.leavemanagement.leaveservice.config.EmployeeServiceProperties;
import com.mindfire.leavemanagement.leaveservice.constant.RequestConstants;
import com.mindfire.leavemanagement.leaveservice.exception.ResourceNotFoundException;
import com.mindfire.leavemanagement.leaveservice.exception.ServiceUnavailableException;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

@Component
public class EmployeeClientImpl implements EmployeeClient {

    static final String CIRCUIT_BREAKER_NAME = "employee-service";

    private static final Logger log = LoggerFactory.getLogger(EmployeeClientImpl.class);
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(2);
    private static final Duration RETRY_BACKOFF = Duration.ofMillis(200);
    private static final int MAX_RETRIES = 2;

    private final WebClient webClient;
    private final CircuitBreakerFactory<?, ?> circuitBreakerFactory;

    public EmployeeClientImpl(
            @LoadBalanced WebClient.Builder webClientBuilder,
            EmployeeServiceProperties employeeServiceProperties,
            CircuitBreakerFactory<?, ?> circuitBreakerFactory) {
        this.webClient =
                webClientBuilder.baseUrl(employeeServiceProperties.url()).build();
        this.circuitBreakerFactory = circuitBreakerFactory;
    }

    @Override
    public EmployeeSummary getEmployee(Long employeeId) {
        HttpHeaders headers = forwardedHeaders();
        return circuitBreakerFactory
                .create(CIRCUIT_BREAKER_NAME)
                .run(() -> fetchEmployee(employeeId, headers), error -> fallback(employeeId, error));
    }

    private EmployeeSummary fetchEmployee(Long employeeId, HttpHeaders headers) {
        return webClient
                .get()
                .uri("/internal/employees/{id}", employeeId)
                .headers(requestHeaders -> requestHeaders.addAll(headers))
                .retrieve()
                .onStatus(
                        status -> status.value() == HttpStatus.NOT_FOUND.value(),
                        response -> Mono.error(new ResourceNotFoundException("Employee", employeeId)))
                .bodyToMono(EmployeeSummary.class)
                .timeout(REQUEST_TIMEOUT)
                .retryWhen(Retry.backoff(MAX_RETRIES, RETRY_BACKOFF).filter(EmployeeClientImpl::isRetryable))
                .block();
    }

    private EmployeeSummary fallback(Long employeeId, Throwable error) {
        if (error instanceof ResourceNotFoundException notFound) {
            throw notFound;
        }
        log.warn("Employee service call failed for employee id={}: {}", employeeId, error.toString());
        throw new ServiceUnavailableException("Employee service is not available, please try again later");
    }

    /**
     * Read on the request thread: the circuit breaker may run the call on another thread,
     * where the security context and MDC are empty.
     */
    private static HttpHeaders forwardedHeaders() {
        HttpHeaders headers = new HttpHeaders();
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof Jwt jwt) {
            headers.setBearerAuth(jwt.getTokenValue());
        }
        String correlationId = MDC.get(RequestConstants.CORRELATION_MDC_KEY);
        if (correlationId != null) {
            headers.set(RequestConstants.CORRELATION_HEADER, correlationId);
        }
        return headers;
    }

    private static boolean isRetryable(Throwable error) {
        return error instanceof WebClientRequestException
                || (error instanceof WebClientResponseException response
                        && response.getStatusCode().is5xxServerError());
    }
}
