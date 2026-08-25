package com.pulseops.incident.dto;

import java.util.List;

public record IncidentPageResponse(
        List<IncidentListItemResponse> items,
        long total,
        int pageNum,
        int pageSize,
        long totalPages
) {
}
