package com.pulseops.incident.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CloseIncidentRequest(
        @NotBlank(message = "关闭说明不能为空")
        @Size(max = 1000, message = "关闭说明长度不能超过 1000 个字符")
        String closeNote
) {
}
