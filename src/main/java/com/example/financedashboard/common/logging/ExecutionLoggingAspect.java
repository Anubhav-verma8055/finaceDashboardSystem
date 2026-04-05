
package com.example.financedashboard.common.logging;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Aspect
@Component
public class ExecutionLoggingAspect {

    private static final Logger log = LoggerFactory.getLogger(ExecutionLoggingAspect.class);

    @Pointcut("@within(org.springframework.web.bind.annotation.RestController)")
    public void restController() {}

    @Pointcut("@within(org.springframework.stereotype.Service)")
    public void serviceBean() {}

    @Around("restController() || serviceBean()")
    public Object trace(ProceedingJoinPoint joinPoint) throws Throwable {
        long start = System.nanoTime();
        String method = joinPoint.getSignature().toShortString();
        if (log.isDebugEnabled()) {
            log.debug("Entering {} args={}", method, describeArgs(joinPoint.getArgs()));
        } else {
            log.info("Entering {}", method);
        }
        try {
            Object result = joinPoint.proceed();
            long tookMs = (System.nanoTime() - start) / 1_000_000;
            if (log.isDebugEnabled()) {
                log.debug("Completed {} in {} ms result={}", method, tookMs, describeValue(result));
            } else {
                log.info("Completed {} in {} ms", method, tookMs);
            }
            return result;
        } catch (Throwable ex) {
            long tookMs = (System.nanoTime() - start) / 1_000_000;
            log.warn("Failed {} in {} ms: {}", method, tookMs, ex.getMessage());
            throw ex;
        }
    }

    private String describeArgs(Object[] args) {
        if (args == null || args.length == 0) {
            return "[]";
        }
        return Arrays.stream(args)
                .map(this::describeValue)
                .collect(Collectors.joining(", ", "[", "]"));
    }

    private String describeValue(Object value) {
        if (value == null) {
            return "null";
        }
        if (value instanceof CharSequence s) {
            return value.getClass().getSimpleName() + "(len=" + s.length() + ")";
        }
        if (value instanceof UUID uuid) {
            return "UUID(" + uuid + ")";
        }
        if (value instanceof Number || value instanceof Boolean || value instanceof Enum<?>) {
            return value.toString();
        }
        if (value instanceof Collection<?> collection) {
            return value.getClass().getSimpleName() + "(size=" + collection.size() + ")";
        }
        if (value instanceof Map<?, ?> map) {
            return value.getClass().getSimpleName() + "(size=" + map.size() + ")";
        }
        Package pkg = value.getClass().getPackage();
        if (pkg != null && pkg.getName().startsWith("com.example.financedashboard")) {
            return value.getClass().getSimpleName();
        }
        return value.getClass().getSimpleName();
    }
}
