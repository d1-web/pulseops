package com.pulseops.execution.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record StartExecutionRequest(
        @NotBlank(message = "任务编码不能为空")
        @Size(max = 100, message = "任务编码不能超过 100 个字符")
        String jobCode
) {
}
