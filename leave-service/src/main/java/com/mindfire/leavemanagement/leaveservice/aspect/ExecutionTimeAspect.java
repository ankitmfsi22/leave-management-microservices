package com.mindfire.leavemanagement.leaveservice.aspect;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Aspect
@Component
public class ExecutionTimeAspect {

    private static final Logger log = LoggerFactory.getLogger(ExecutionTimeAspect.class);
    private static final long SLOW_THRESHOLD_MS = 500;

    @Around("within(com.mindfire.leavemanagement.leaveservice.service..*)"
            + " || within(com.mindfire.leavemanagement.leaveservice.client..*)")
    public Object measureExecutionTime(ProceedingJoinPoint joinPoint) throws Throwable {
        long start = System.nanoTime();
        try {
            return joinPoint.proceed();
        } finally {
            long elapsedMs = (System.nanoTime() - start) / 1_000_000;
            String method = joinPoint.getSignature().toShortString();
            if (elapsedMs > SLOW_THRESHOLD_MS) {
                log.warn("Slow method {} took {} ms", method, elapsedMs);
            } else {
                log.debug("{} took {} ms", method, elapsedMs);
            }
        }
    }
}
