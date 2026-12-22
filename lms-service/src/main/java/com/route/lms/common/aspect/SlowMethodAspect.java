package com.route.lms.common.aspect;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Slf4j
@Aspect
@Component
public class SlowMethodAspect {

    private final long thresholdMs;

    public SlowMethodAspect(@Value("${app.performance.slow-method-threshold-ms:500}") long thresholdMs) {
        this.thresholdMs = thresholdMs;
    }

    // Every method of every class in a "service" package of the application
    @Around("within(com.route.lms..service..*)")
    public Object logSlowMethods(ProceedingJoinPoint joinPoint) throws Throwable {
        long startNanos = System.nanoTime();
        try {
            return joinPoint.proceed();
        } finally {
            long durationMs = (System.nanoTime() - startNanos) / 1_000_000;
            if (durationMs > thresholdMs) {
                log.warn("Slow method: {}.{}() took {} ms (limit {} ms)",
                        joinPoint.getSignature().getDeclaringType().getSimpleName(),
                        joinPoint.getSignature().getName(), durationMs, thresholdMs);
            }
        }
    }
}