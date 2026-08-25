package com.pulseops.execution.dto;

public record TimeoutScanResult(
        int timedOutExecutions,
        int createdIncidents
) {
}
