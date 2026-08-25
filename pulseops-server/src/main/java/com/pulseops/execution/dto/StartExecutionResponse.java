package com.pulseops.execution.dto;

import java.time.LocalDateTime;

public record StartExecutionResponse(
        String executionId,
        String jobCode,
        String status,
        LocalDateTime startedAt
) {
}
