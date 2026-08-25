package com.pulseops.execution.dto;

import java.time.LocalDateTime;

public record FinishExecutionResponse(
        String executionId,
        String status,
        LocalDateTime finishedAt,
        String failureMessage,
        Long actualCount
) {
}
