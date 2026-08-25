package com.pulseops.incident.controller;

import com.pulseops.common.api.ApiResponse;
import com.pulseops.incident.dto.CloseIncidentRequest;
import com.pulseops.incident.dto.IncidentCloseResponse;
import com.pulseops.incident.dto.IncidentRecoveryResponse;
import com.pulseops.incident.dto.IncidentStatusResponse;
import com.pulseops.incident.dto.RecoverIncidentRequest;
import com.pulseops.incident.service.IncidentStatusService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/applications/{applicationId}/incidents")
public class IncidentStatusController {

    private final IncidentStatusService incidentStatusService;

    public IncidentStatusController(IncidentStatusService incidentStatusService) {
        this.incidentStatusService = incidentStatusService;
    }

    @PostMapping("/{incidentId}/start-processing")
    public ApiResponse<IncidentStatusResponse> startProcessing(
            @PathVariable Long applicationId,
            @PathVariable Long incidentId) {
        return ApiResponse.success(
                incidentStatusService.startProcessing(applicationId, incidentId));
    }

    @PostMapping("/{incidentId}/recover")
    public ApiResponse<IncidentRecoveryResponse> recover(
            @PathVariable Long applicationId,
            @PathVariable Long incidentId,
            @Valid @RequestBody RecoverIncidentRequest request) {
        return ApiResponse.success(
                incidentStatusService.recover(applicationId, incidentId, request));
    }

    @PostMapping("/{incidentId}/close")
    public ApiResponse<IncidentCloseResponse> close(
            @PathVariable Long applicationId,
            @PathVariable Long incidentId,
            @Valid @RequestBody CloseIncidentRequest request) {
        return ApiResponse.success(
                incidentStatusService.close(applicationId, incidentId, request));
    }
}
