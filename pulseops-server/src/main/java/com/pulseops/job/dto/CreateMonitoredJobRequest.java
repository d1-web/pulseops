package com.pulseops.job.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record CreateMonitoredJobRequest(
        @NotBlank(message = "任务编码不能为空")
        @Size(max = 100, message = "任务编码不能超过100个字符")
        @Pattern(regexp = "^[A-Za-z0-9._-]+$", message = "任务编码只能包含字母、数字、点、下划线和短横线")
        String jobCode,

        @NotBlank(message = "任务名称不能为空")
        @Size(max = 100, message = "任务名称不能超过100个字符")
        String name,

        @NotBlank(message = "Cron 表达式不能为空")
        @Size(max = 100, message = "Cron 表达式不能超过100个字符")
        String cronExpression,

        @NotNull(message = "最大执行时长不能为空")
        @Min(value = 1, message = "最大执行时长必须大于0秒")
        @Max(value = 604800, message = "最大执行时长不能超过7天")
        Integer maxDurationSeconds,

        @NotNull(message = "宽限时间不能为空")
        @Min(value = 0, message = "宽限时间不能小于0秒")
        @Max(value = 86400, message = "宽限时间不能超过1天")
        Integer graceSeconds,

        @PositiveOrZero(message = "最低期望处理数量不能小于0")
        Long minExpectedCount
) {
}
