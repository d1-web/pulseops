package com.pulseops.execution.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record FailExecutionRequest(
        @NotBlank(message = "失败原因不能为空")
        @Size(max = 1000, message = "失败原因不能超过 1000 个字符")
        String failureMessage
) {
}
