package com.pulseops.job.controller;

import com.pulseops.common.api.ApiResponse;
import com.pulseops.job.dto.CreateMonitoredJobRequest;
import com.pulseops.job.dto.MonitoredJobResponse;
import com.pulseops.job.service.MonitoredJobService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/applications/{applicationId}/jobs")
public class MonitoredJobController {

    private final MonitoredJobService monitoredJobService;

    public MonitoredJobController(MonitoredJobService monitoredJobService) {
        this.monitoredJobService = monitoredJobService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<MonitoredJobResponse> create(
            @PathVariable Long applicationId,
            @Valid @RequestBody CreateMonitoredJobRequest request) {
        return ApiResponse.success(monitoredJobService.create(applicationId, request));
    }
}
