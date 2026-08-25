package com.pulseops.starter.aop;

import com.pulseops.starter.annotation.PulseMonitoredJob;
import com.pulseops.starter.client.PulseOpsReporterClient;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;

import java.util.Optional;

@Aspect
public class PulseMonitoredJobAspect {

    private static final int MAX_FAILURE_MESSAGE_LENGTH = 1000;

    private final PulseOpsReporterClient reporterClient;

    public PulseMonitoredJobAspect(PulseOpsReporterClient reporterClient) {
        this.reporterClient = reporterClient;
    }

    @Around("@annotation(monitoredJob)")
    public Object reportExecution(ProceedingJoinPoint joinPoint,
                                  PulseMonitoredJob monitoredJob) throws Throwable {
        Optional<String> executionId = reporterClient.tryStart(monitoredJob.code());
        try {
            Object result = joinPoint.proceed();
            executionId.ifPresent(reporterClient::trySuccess);
            return result;
        } catch (Throwable throwable) {
            executionId.ifPresent(id ->
                    reporterClient.tryFail(id, normalizeFailureMessage(throwable)));
            throw throwable;
        }
    }

    private String normalizeFailureMessage(Throwable throwable) {
        String message = throwable.getMessage();
        if (message == null || message.isBlank()) {
            message = throwable.getClass().getSimpleName();
        } else {
            message = message.trim();
        }
        return message.length() <= MAX_FAILURE_MESSAGE_LENGTH
                ? message
                : message.substring(0, MAX_FAILURE_MESSAGE_LENGTH);
    }
}
