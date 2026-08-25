package com.pulseops.execution.service;

import com.pulseops.execution.dto.TimeoutScanResult;
import com.pulseops.execution.mapper.JobExecutionMapper;
import com.pulseops.incident.service.IncidentService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class ExecutionTimeoutService {

    private final JobExecutionMapper jobExecutionMapper;
    private final IncidentService incidentService;

    public ExecutionTimeoutService(JobExecutionMapper jobExecutionMapper,
                                   IncidentService incidentService) {
        this.jobExecutionMapper = jobExecutionMapper;
        this.incidentService = incidentService;
    }

    @Transactional
    public TimeoutScanResult detectTimeouts(LocalDateTime detectedAt) {
        int timedOutExecutions = jobExecutionMapper.markTimedOutExecutions(detectedAt);
        int createdIncidents = incidentService.createMissingTimeoutIncidents(detectedAt);
        return new TimeoutScanResult(timedOutExecutions, createdIncidents);
    }
}
