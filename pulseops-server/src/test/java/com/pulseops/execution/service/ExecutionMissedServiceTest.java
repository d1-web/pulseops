package com.pulseops.execution.service;

import com.pulseops.execution.dto.MissedScanResult;
import com.pulseops.execution.mapper.JobExecutionMapper;
import com.pulseops.incident.service.IncidentService;
import com.pulseops.job.domain.MonitoredJob;
import com.pulseops.job.mapper.MonitoredJobMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExecutionMissedServiceTest {

    @Mock
    private MonitoredJobMapper monitoredJobMapper;

    @Mock
    private JobExecutionMapper jobExecutionMapper;

    @Mock
    private IncidentService incidentService;

    @Test
    void shouldInitializeExistingJobWithoutHistoricalBackfill() {
        LocalDateTime detectedAt = LocalDateTime.of(2026, 8, 24, 10, 0, 30);
        MonitoredJob job = job(null, 30);
        when(monitoredJobMapper.selectEnabledForMissedScan()).thenReturn(List.of(job));
        when(monitoredJobMapper.initializeNextExpectedAtIfMissing(
                10L, LocalDateTime.of(2026, 8, 24, 10, 1), detectedAt))
                .thenReturn(1);

        MissedScanResult result = createService().detectMissedExecutions(detectedAt);

        assertThat(result.initializedJobs()).isEqualTo(1);
        assertThat(result.missedExecutions()).isZero();
        verify(jobExecutionMapper, never()).insertMissedExecutionIfNoStart(
                anyString(),
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(),
                anyString());
    }

    @Test
    void shouldCreateMissedExecutionAndOpenIncidentAfterGracePeriod() {
        LocalDateTime expectedAt = LocalDateTime.of(2026, 8, 24, 10, 0);
        LocalDateTime detectedAt = expectedAt.plusSeconds(30);
        MonitoredJob job = job(expectedAt, 30);
        when(monitoredJobMapper.selectEnabledForMissedScan()).thenReturn(List.of(job));
        when(jobExecutionMapper.insertMissedExecutionIfNoStart(
                anyString(),
                org.mockito.ArgumentMatchers.eq(1L),
                org.mockito.ArgumentMatchers.eq(10L),
                org.mockito.ArgumentMatchers.eq(expectedAt),
                org.mockito.ArgumentMatchers.eq(expectedAt.plusMinutes(1)),
                org.mockito.ArgumentMatchers.eq(detectedAt),
                org.mockito.ArgumentMatchers.eq(detectedAt),
                org.mockito.ArgumentMatchers.contains("仍未收到 start 上报")))
                .thenReturn(1);
        when(incidentService.createMissingMissedIncident(10L, expectedAt, detectedAt))
                .thenReturn(1);
        when(monitoredJobMapper.advanceNextExpectedAt(
                10L, expectedAt, expectedAt.plusMinutes(1), detectedAt))
                .thenReturn(1);

        MissedScanResult result = createService().detectMissedExecutions(detectedAt);

        assertThat(result.missedExecutions()).isEqualTo(1);
        assertThat(result.createdIncidents()).isEqualTo(1);
        verify(monitoredJobMapper).advanceNextExpectedAt(
                10L, expectedAt, expectedAt.plusMinutes(1), detectedAt);
    }

    @Test
    void shouldAdvanceScheduleWithoutMissedRecordWhenStartExists() {
        LocalDateTime expectedAt = LocalDateTime.of(2026, 8, 24, 10, 0);
        LocalDateTime detectedAt = expectedAt.plusSeconds(30);
        MonitoredJob job = job(expectedAt, 30);
        when(monitoredJobMapper.selectEnabledForMissedScan()).thenReturn(List.of(job));
        when(jobExecutionMapper.insertMissedExecutionIfNoStart(
                anyString(),
                org.mockito.ArgumentMatchers.eq(1L),
                org.mockito.ArgumentMatchers.eq(10L),
                org.mockito.ArgumentMatchers.eq(expectedAt),
                org.mockito.ArgumentMatchers.eq(expectedAt.plusMinutes(1)),
                org.mockito.ArgumentMatchers.eq(detectedAt),
                org.mockito.ArgumentMatchers.eq(detectedAt),
                org.mockito.ArgumentMatchers.anyString()))
                .thenReturn(0);
        when(incidentService.createMissingMissedIncident(10L, expectedAt, detectedAt))
                .thenReturn(0);
        when(monitoredJobMapper.advanceNextExpectedAt(
                10L, expectedAt, expectedAt.plusMinutes(1), detectedAt))
                .thenReturn(1);

        MissedScanResult result = createService().detectMissedExecutions(detectedAt);

        assertThat(result.missedExecutions()).isZero();
        assertThat(result.createdIncidents()).isZero();
        verify(monitoredJobMapper).advanceNextExpectedAt(
                10L, expectedAt, expectedAt.plusMinutes(1), detectedAt);
    }

    private MonitoredJob job(LocalDateTime nextExpectedAt, int graceSeconds) {
        MonitoredJob job = new MonitoredJob();
        job.setId(10L);
        job.setApplicationId(1L);
        job.setJobCode("missed-demo-job");
        job.setName("漏跑演示任务");
        job.setCronExpression("0 * * * * ?");
        job.setGraceSeconds(graceSeconds);
        job.setNextExpectedAt(nextExpectedAt);
        job.setStatus("ENABLED");
        return job;
    }

    private ExecutionMissedService createService() {
        return new ExecutionMissedService(
                monitoredJobMapper,
                jobExecutionMapper,
                incidentService);
    }
}
