package com.pulseops.application.dto;

import java.time.LocalDateTime;

public record ApplicationResponse(
        Long id,
        String name,
        String description,
        String status,
        String integrationKey,
        String keyPrefix,
        LocalDateTime createdAt
) {
}
