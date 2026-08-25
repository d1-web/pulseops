package com.pulseops.incident.dto;

import java.time.LocalDateTime;

public record IncidentCloseResponse(
        Long incidentId,
        String previousStatus,
        String status,
        String closeNote,
        LocalDateTime closedAt
) {
}
