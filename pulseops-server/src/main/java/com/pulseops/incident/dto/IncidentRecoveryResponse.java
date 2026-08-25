package com.pulseops.incident.dto;

import java.time.LocalDateTime;

public record IncidentRecoveryResponse(
        Long incidentId,
        String previousStatus,
        String status,
        String verificationExecutionId,
        LocalDateTime recoveredAt
) {
}
