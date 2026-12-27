package com.mindfire.leavemanagement.leaveservice.aspect;

import com.mindfire.leavemanagement.leaveservice.tenant.TenantContext;
import java.util.Arrays;
import java.util.stream.Collectors;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.AfterThrowing;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Aspect
@Component
public class AuditLogAspect {

    private static final Logger auditLog = LoggerFactory.getLogger("AUDIT");
    private static final String SYSTEM_ACTOR = "system";

    @AfterReturning("@annotation(auditable)")
    public void logSuccess(JoinPoint joinPoint, Auditable auditable) {
        auditLog.info(
                "action={} outcome=SUCCESS tenant={} actor={} targetIds={}",
                auditable.action(),
                currentTenant(),
                currentActor(),
                targetIds(joinPoint));
    }

    @AfterThrowing(pointcut = "@annotation(auditable)", throwing = "exception")
    public void logFailure(JoinPoint joinPoint, Auditable auditable, RuntimeException exception) {
        auditLog.warn(
                "action={} outcome=FAILURE tenant={} actor={} targetIds={} reason={}",
                auditable.action(),
                currentTenant(),
                currentActor(),
                targetIds(joinPoint),
                exception.getClass().getSimpleName());
    }

    private String currentTenant() {
        return TenantContext.getTenantId().orElse("-");
    }

    private String currentActor() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.isAuthenticated() ? authentication.getName() : SYSTEM_ACTOR;
    }

    private String targetIds(JoinPoint joinPoint) {
        return Arrays.stream(joinPoint.getArgs())
                .filter(Long.class::isInstance)
                .map(String::valueOf)
                .collect(Collectors.joining(",", "[", "]"));
    }
}
