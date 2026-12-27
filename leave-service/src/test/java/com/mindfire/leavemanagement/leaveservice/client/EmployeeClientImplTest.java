package com.mindfire.leavemanagement.leaveservice.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.mindfire.leavemanagement.leaveservice.config.EmployeeServiceProperties;
import com.mindfire.leavemanagement.leaveservice.constant.RequestConstants;
import com.mindfire.leavemanagement.leaveservice.enums.Role;
import com.mindfire.leavemanagement.leaveservice.exception.ResourceNotFoundException;
import com.mindfire.leavemanagement.leaveservice.exception.ServiceUnavailableException;
import java.io.IOException;
import java.util.function.Function;
import java.util.function.Supplier;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.cloud.client.circuitbreaker.CircuitBreaker;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.reactive.function.client.WebClient;

class EmployeeClientImplTest {

    private static final String EMPLOYEE_JSON =
            """
            {"id":5,"employeeCode":"EMP1005","fullName":"Rahul Verma","email":"rahul@leave.dev",
             "role":"EMPLOYEE","managerId":2,"active":true}
            """;

    private MockWebServer server;
    private EmployeeClientImpl employeeClient;

    @BeforeEach
    void setUp() throws IOException {
        server = new MockWebServer();
        server.start();
        CircuitBreakerFactory<?, ?> circuitBreakerFactory = mock(CircuitBreakerFactory.class);
        when(circuitBreakerFactory.create(anyString())).thenReturn(new PassThroughCircuitBreaker());
        String baseUrl = "http://" + server.getHostName() + ":" + server.getPort();
        employeeClient = new EmployeeClientImpl(
                WebClient.builder(), new EmployeeServiceProperties(baseUrl), circuitBreakerFactory);

        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "HS256")
                .subject("2")
                .build();
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken(jwt, null));
        MDC.put(RequestConstants.CORRELATION_MDC_KEY, "corr-123");
    }

    @AfterEach
    void tearDown() throws IOException {
        server.shutdown();
        SecurityContextHolder.clearContext();
        MDC.clear();
    }

    @Test
    void getEmployeeReturnsSummaryAndForwardsTokenAndCorrelationId() throws InterruptedException {
        server.enqueue(jsonResponse(200, EMPLOYEE_JSON));

        EmployeeSummary summary = employeeClient.getEmployee(5L);

        assertThat(summary.fullName()).isEqualTo("Rahul Verma");
        assertThat(summary.role()).isEqualTo(Role.EMPLOYEE);
        assertThat(summary.managerId()).isEqualTo(2L);
        RecordedRequest request = server.takeRequest();
        assertThat(request.getPath()).isEqualTo("/internal/employees/5");
        assertThat(request.getHeader("Authorization")).isEqualTo("Bearer test-token");
        assertThat(request.getHeader(RequestConstants.CORRELATION_HEADER)).isEqualTo("corr-123");
    }

    @Test
    void getEmployeeThrowsNotFoundWithoutRetry() {
        server.enqueue(jsonResponse(404, "{}"));

        assertThatThrownBy(() -> employeeClient.getEmployee(5L)).isInstanceOf(ResourceNotFoundException.class);
        assertThat(server.getRequestCount()).isEqualTo(1);
    }

    @Test
    void getEmployeeRetriesServerErrorsThenReportsUnavailable() {
        server.enqueue(jsonResponse(500, "{}"));
        server.enqueue(jsonResponse(500, "{}"));
        server.enqueue(jsonResponse(500, "{}"));

        assertThatThrownBy(() -> employeeClient.getEmployee(5L)).isInstanceOf(ServiceUnavailableException.class);
        assertThat(server.getRequestCount()).isEqualTo(3);
    }

    private static MockResponse jsonResponse(int status, String body) {
        return new MockResponse()
                .setResponseCode(status)
                .setHeader("Content-Type", "application/json")
                .setBody(body);
    }

    private static final class PassThroughCircuitBreaker implements CircuitBreaker {

        @Override
        public <T> T run(Supplier<T> toRun, Function<Throwable, T> fallback) {
            try {
                return toRun.get();
            } catch (RuntimeException ex) {
                return fallback.apply(ex);
            }
        }
    }
}
