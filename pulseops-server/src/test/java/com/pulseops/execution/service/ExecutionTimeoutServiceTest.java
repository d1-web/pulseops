package com.pulseops.execution.service;

import com.pulseops.execution.dto.TimeoutScanResult;
import com.pulseops.execution.mapper.JobExecutionMapper;
import com.pulseops.incident.service.IncidentService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExecutionTimeoutServiceTest {

    @Mock
    private JobExecutionMapper jobExecutionMapper;

    @Mock
    private IncidentService incidentService;

    @Test
    void shouldMarkExpiredRunningExecutionsAsTimeout() {
        LocalDateTime detectedAt = LocalDateTime.of(2026, 8, 23, 10, 0, 0);
        when(jobExecutionMapper.markTimedOutExecutions(detectedAt)).thenReturn(2);
        when(incidentService.createMissingTimeoutIncidents(detectedAt)).thenReturn(2);

        TimeoutScanResult result = new ExecutionTimeoutService(jobExecutionMapper, incidentService)
                .detectTimeouts(detectedAt);

        assertThat(result.timedOutExecutions()).isEqualTo(2);
        assertThat(result.createdIncidents()).isEqualTo(2);
        verify(jobExecutionMapper).markTimedOutExecutions(detectedAt);
        verify(incidentService).createMissingTimeoutIncidents(detectedAt);
    }

    @Test
    void shouldBackfillIncidentForExistingTimeoutExecution() {
        LocalDateTime detectedAt = LocalDateTime.of(2026, 8, 23, 10, 0, 0);
        when(jobExecutionMapper.markTimedOutExecutions(detectedAt)).thenReturn(0);
        when(incidentService.createMissingTimeoutIncidents(detectedAt)).thenReturn(1);

        TimeoutScanResult result = new ExecutionTimeoutService(jobExecutionMapper, incidentService)
                .detectTimeouts(detectedAt);

        assertThat(result.timedOutExecutions()).isZero();
        assertThat(result.createdIncidents()).isEqualTo(1);
    }
}
