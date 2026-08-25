package com.pulseops.demo.dto;

public record PulseOpsApiResponse<T>(
        int code,
        String message,
        T data
) {
}
