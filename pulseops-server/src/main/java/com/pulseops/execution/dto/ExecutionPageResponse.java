package com.pulseops.execution.dto;

import java.util.List;

public record ExecutionPageResponse(
        List<ExecutionListItemResponse> items,
        long total,
        int pageNum,
        int pageSize,
        long totalPages
) {
}
