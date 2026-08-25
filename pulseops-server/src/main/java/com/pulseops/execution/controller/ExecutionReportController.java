package com.pulseops.execution.controller;

import com.pulseops.common.api.ApiResponse;
import com.pulseops.execution.dto.FailExecutionRequest;
import com.pulseops.execution.dto.FinishExecutionResponse;
import com.pulseops.execution.dto.StartExecutionRequest;
import com.pulseops.execution.dto.StartExecutionResponse;
import com.pulseops.execution.dto.SuccessExecutionRequest;
import com.pulseops.execution.service.ExecutionReportService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PathVariable;

@RestController
@RequestMapping("/api/v1/ingest/executions")
public class ExecutionReportController {

    private final ExecutionReportService executionReportService;

    public ExecutionReportController(ExecutionReportService executionReportService) {
        this.executionReportService = executionReportService;
    }

    @PostMapping("/start")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<StartExecutionResponse> start(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Valid @RequestBody StartExecutionRequest request) {
        return ApiResponse.success(executionReportService.start(authorization, request));
    }

    @PostMapping("/{executionId}/success")
    public ApiResponse<FinishExecutionResponse> success(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable String executionId,
            @Valid @RequestBody(required = false) SuccessExecutionRequest request) {
        return ApiResponse.success(executionReportService.success(authorization, executionId, request));
    }

    @PostMapping("/{executionId}/fail")
    public ApiResponse<FinishExecutionResponse> fail(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable String executionId,
            @Valid @RequestBody FailExecutionRequest request) {
        return ApiResponse.success(executionReportService.fail(authorization, executionId, request));
    }
}
