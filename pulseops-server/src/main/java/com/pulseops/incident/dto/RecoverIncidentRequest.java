package com.pulseops.incident.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RecoverIncidentRequest(
        @NotBlank(message = "验证执行 ID 不能为空")
        @Size(max = 36, message = "验证执行 ID 长度不能超过 36 个字符")
        String verificationExecutionId
) {
}
