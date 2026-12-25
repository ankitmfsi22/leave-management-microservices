package com.mindfire.leavemanagement.employeeservice.tenant;

import com.mindfire.leavemanagement.employeeservice.constant.RequestConstants;
import com.mindfire.leavemanagement.employeeservice.exception.InvalidTenantException;
import com.mindfire.leavemanagement.employeeservice.security.JwtClaims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;

@Component
public class TenantFilter extends OncePerRequestFilter {

    private static final List<String> SKIPPED_PATHS = List.of("/actuator", "/swagger-ui", "/v3/api-docs");

    private final TenantProperties tenantProperties;
    private final HandlerExceptionResolver exceptionResolver;

    public TenantFilter(
            TenantProperties tenantProperties,
            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver exceptionResolver) {
        this.tenantProperties = tenantProperties;
        this.exceptionResolver = exceptionResolver;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return SKIPPED_PATHS.stream().anyMatch(path::startsWith);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String tenantId = resolveTenant(request);
        if (!tenantProperties.isKnown(tenantId)) {
            exceptionResolver.resolveException(request, response, null, new InvalidTenantException());
            return;
        }
        TenantContext.setTenantId(tenantId);
        try {
            chain.doFilter(request, response);
        } finally {
            TenantContext.clear();
        }
    }

    private String resolveTenant(HttpServletRequest request) {
        String headerTenant = request.getHeader(RequestConstants.TENANT_HEADER);
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof Jwt jwt) {
            String tokenTenant = jwt.getClaimAsString(JwtClaims.TENANT);
            if (headerTenant != null && !Objects.equals(headerTenant, tokenTenant)) {
                return null;
            }
            return tokenTenant;
        }
        return headerTenant;
    }
}
