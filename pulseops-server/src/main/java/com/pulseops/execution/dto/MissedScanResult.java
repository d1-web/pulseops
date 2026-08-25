package com.pulseops.execution.dto;

public record MissedScanResult(
        int initializedJobs,
        int missedExecutions,
        int createdIncidents
) {
}
