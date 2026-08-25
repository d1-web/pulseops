package com.pulseops.execution.dto;

import jakarta.validation.constraints.PositiveOrZero;

public record SuccessExecutionRequest(
        @PositiveOrZero(message = "实际处理数量不能小于0")
        Long actualCount
) {
}
