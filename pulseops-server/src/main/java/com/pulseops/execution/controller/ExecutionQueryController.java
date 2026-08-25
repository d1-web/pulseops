package com.pulseops.execution.controller;

import com.pulseops.common.api.ApiResponse;
import com.pulseops.execution.dto.ExecutionPageResponse;
import com.pulseops.execution.service.ExecutionQueryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/applications/{applicationId}/jobs/{jobId}/executions")
public class ExecutionQueryController {

    private final ExecutionQueryService executionQueryService;

    public ExecutionQueryController(ExecutionQueryService executionQueryService) {
        this.executionQueryService = executionQueryService;
    }

    @GetMapping
    public ApiResponse<ExecutionPageResponse> list(
            @PathVariable Long applicationId,
            @PathVariable Long jobId,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize) {
        return ApiResponse.success(
                executionQueryService.listByJob(applicationId, jobId, pageNum, pageSize));
    }
}
