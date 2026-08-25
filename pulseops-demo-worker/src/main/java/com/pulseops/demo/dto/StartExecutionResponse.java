package com.pulseops.demo.dto;

import java.time.LocalDateTime;

public record StartExecutionResponse(
        String executionId,
        String jobCode,
        String status,
        LocalDateTime startedAt
) {
}
