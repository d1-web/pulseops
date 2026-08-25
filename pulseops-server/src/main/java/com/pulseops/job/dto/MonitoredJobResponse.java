package com.pulseops.job.dto;

import java.time.LocalDateTime;

public record MonitoredJobResponse(
        Long id,
        Long applicationId,
        String jobCode,
        String name,
        String cronExpression,
        Integer maxDurationSeconds,
        Integer graceSeconds,
        Long minExpectedCount,
        String status,
        LocalDateTime createdAt
) {
}
