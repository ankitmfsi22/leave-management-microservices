package com.mindfire.leavemanagement.employeeservice.tenant;

import com.mindfire.leavemanagement.employeeservice.constant.RequestConstants;
import com.mindfire.leavemanagement.employeeservice.exception.InvalidTenantException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;

@Component
public class TenantFilter extends OncePerRequestFilter {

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
        return request.getRequestURI().startsWith("/actuator");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String tenantId = request.getHeader(RequestConstants.TENANT_HEADER);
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
}
