package com.pulseops.execution.dto;

import java.time.LocalDateTime;

public record ExecutionListItemResponse(
        String executionId,
        String status,
        LocalDateTime scheduledAt,
        LocalDateTime startedAt,
        LocalDateTime finishedAt,
        Long durationMs,
        String failureMessage,
        Long actualCount
) {
}
