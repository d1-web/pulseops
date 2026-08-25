package com.pulseops.incident.dto;

import java.time.LocalDateTime;

public record IncidentStatusResponse(
        Long incidentId,
        String previousStatus,
        String status,
        LocalDateTime updatedAt
) {
}
