package com.pulseops.incident.controller;

import com.pulseops.common.api.ApiResponse;
import com.pulseops.incident.dto.IncidentPageResponse;
import com.pulseops.incident.service.IncidentQueryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/applications/{applicationId}/incidents")
public class IncidentQueryController {

    private final IncidentQueryService incidentQueryService;

    public IncidentQueryController(IncidentQueryService incidentQueryService) {
        this.incidentQueryService = incidentQueryService;
    }

    @GetMapping
    public ApiResponse<IncidentPageResponse> list(
            @PathVariable Long applicationId,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize) {
        return ApiResponse.success(
                incidentQueryService.listByApplication(applicationId, pageNum, pageSize));
    }
}
