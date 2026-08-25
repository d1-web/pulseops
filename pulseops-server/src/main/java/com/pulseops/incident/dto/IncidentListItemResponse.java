package com.pulseops.incident.dto;

import java.time.LocalDateTime;

public record IncidentListItemResponse(
        Long incidentId,
        Long jobId,
        String executionId,
        String incidentType,
        String status,
        String title,
        String summary,
        LocalDateTime detectedAt,
        LocalDateTime createdAt
) {
}
