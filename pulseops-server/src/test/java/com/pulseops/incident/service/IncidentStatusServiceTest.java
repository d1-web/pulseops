package com.pulseops.incident.service;

import com.pulseops.application.domain.MonitoredApplication;
import com.pulseops.application.mapper.ApplicationMapper;
import com.pulseops.common.exception.ApiException;
import com.pulseops.execution.domain.JobExecution;
import com.pulseops.execution.mapper.JobExecutionMapper;
import com.pulseops.incident.domain.Incident;
import com.pulseops.incident.dto.CloseIncidentRequest;
import com.pulseops.incident.dto.IncidentCloseResponse;
import com.pulseops.incident.dto.IncidentRecoveryResponse;
import com.pulseops.incident.dto.IncidentStatusResponse;
import com.pulseops.incident.dto.RecoverIncidentRequest;
import com.pulseops.incident.mapper.IncidentMapper;
import com.pulseops.incident.mapper.IncidentOperationLogMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IncidentStatusServiceTest {

    @Mock
    private ApplicationMapper applicationMapper;

    @Mock
    private IncidentMapper incidentMapper;

    @Mock
    private JobExecutionMapper jobExecutionMapper;

    @Mock
    private IncidentOperationLogMapper incidentOperationLogMapper;

    @Test
    void shouldStartProcessingOpenIncident() {
        mockApplication(1L);
        when(incidentMapper.selectByApplicationIdAndId(1L, 100L))
                .thenReturn(incident(100L, "OPEN"));
        when(incidentMapper.startProcessingIfAllowed(
                eq(1L), eq(100L), any(LocalDateTime.class)))
                .thenReturn(1);

        IncidentStatusResponse response = createService().startProcessing(1L, 100L);

        assertThat(response.incidentId()).isEqualTo(100L);
        assertThat(response.previousStatus()).isEqualTo("OPEN");
        assertThat(response.status()).isEqualTo("PROCESSING");
        assertThat(response.updatedAt()).isNotNull();
        verify(incidentOperationLogMapper).insert(
                eq(1L),
                eq(100L),
                eq("START_PROCESSING"),
                eq("OPEN"),
                eq("PROCESSING"),
                isNull(),
                eq(response.updatedAt()));
    }

    @Test
    void shouldStartProcessingAcknowledgedIncident() {
        mockApplication(1L);
        when(incidentMapper.selectByApplicationIdAndId(1L, 100L))
                .thenReturn(incident(100L, "ACKNOWLEDGED"));
        when(incidentMapper.startProcessingIfAllowed(
                eq(1L), eq(100L), any(LocalDateTime.class)))
                .thenReturn(1);

        IncidentStatusResponse response = createService().startProcessing(1L, 100L);

        assertThat(response.previousStatus()).isEqualTo("ACKNOWLEDGED");
        assertThat(response.status()).isEqualTo("PROCESSING");
    }

    @Test
    void shouldRejectIncidentOutsideApplication() {
        mockApplication(1L);
        when(incidentMapper.selectByApplicationIdAndId(1L, 999L)).thenReturn(null);

        assertThatThrownBy(() -> createService().startProcessing(1L, 999L))
                .isInstanceOf(ApiException.class)
                .satisfies(exception -> assertThat(((ApiException) exception).getStatus())
                        .isEqualTo(HttpStatus.NOT_FOUND));

        verify(incidentMapper, never()).startProcessingIfAllowed(any(), any(), any());
    }

    @Test
    void shouldRejectStartingProcessingTwice() {
        mockApplication(1L);
        when(incidentMapper.selectByApplicationIdAndId(1L, 100L))
                .thenReturn(incident(100L, "PROCESSING"));

        assertThatThrownBy(() -> createService().startProcessing(1L, 100L))
                .isInstanceOf(ApiException.class)
                .satisfies(exception -> assertThat(((ApiException) exception).getStatus())
                        .isEqualTo(HttpStatus.CONFLICT));

        verify(incidentMapper, never()).startProcessingIfAllowed(any(), any(), any());
    }

    @Test
    void shouldRejectConcurrentStatusChange() {
        mockApplication(1L);
        when(incidentMapper.selectByApplicationIdAndId(1L, 100L))
                .thenReturn(incident(100L, "OPEN"));
        when(incidentMapper.startProcessingIfAllowed(
                eq(1L), eq(100L), any(LocalDateTime.class)))
                .thenReturn(0);

        assertThatThrownBy(() -> createService().startProcessing(1L, 100L))
                .isInstanceOf(ApiException.class)
                .satisfies(exception -> assertThat(((ApiException) exception).getStatus())
                        .isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    void shouldRecoverProcessingIncidentWithNewSuccessfulExecution() {
        LocalDateTime detectedAt = LocalDateTime.of(2026, 8, 23, 10, 0);
        mockApplication(1L);
        when(incidentMapper.selectByApplicationIdAndId(1L, 100L))
                .thenReturn(incident(100L, "PROCESSING", 10L, detectedAt));
        when(jobExecutionMapper.selectByApplicationIdAndExecutionId(1L, "execution-success"))
                .thenReturn(execution(200L, 10L, "SUCCESS", detectedAt.plusMinutes(1)));
        when(incidentMapper.recoverIfProcessing(
                eq(1L), eq(100L), eq(200L), any(LocalDateTime.class)))
                .thenReturn(1);

        IncidentRecoveryResponse response = createService().recover(
                1L,
                100L,
                new RecoverIncidentRequest(" execution-success "));

        assertThat(response.incidentId()).isEqualTo(100L);
        assertThat(response.previousStatus()).isEqualTo("PROCESSING");
        assertThat(response.status()).isEqualTo("RECOVERED");
        assertThat(response.verificationExecutionId()).isEqualTo("execution-success");
        assertThat(response.recoveredAt()).isNotNull();
        verify(incidentOperationLogMapper).insert(
                eq(1L),
                eq(100L),
                eq("RECOVER"),
                eq("PROCESSING"),
                eq("RECOVERED"),
                eq("verificationExecutionId=execution-success"),
                eq(response.recoveredAt()));
    }

    @Test
    void shouldRejectRecoveryWhenIncidentIsNotProcessing() {
        mockApplication(1L);
        when(incidentMapper.selectByApplicationIdAndId(1L, 100L))
                .thenReturn(incident(100L, "OPEN"));

        assertConflict(() -> createService().recover(
                1L, 100L, new RecoverIncidentRequest("execution-success")));

        verify(jobExecutionMapper, never())
                .selectByApplicationIdAndExecutionId(any(), any());
    }

    @Test
    void shouldRejectRecoveryWithExecutionFromAnotherJob() {
        LocalDateTime detectedAt = LocalDateTime.of(2026, 8, 23, 10, 0);
        mockApplication(1L);
        when(incidentMapper.selectByApplicationIdAndId(1L, 100L))
                .thenReturn(incident(100L, "PROCESSING", 10L, detectedAt));
        when(jobExecutionMapper.selectByApplicationIdAndExecutionId(1L, "execution-success"))
                .thenReturn(execution(200L, 99L, "SUCCESS", detectedAt.plusMinutes(1)));

        assertConflict(() -> createService().recover(
                1L, 100L, new RecoverIncidentRequest("execution-success")));

        verify(incidentMapper, never()).recoverIfProcessing(any(), any(), any(), any());
    }

    @Test
    void shouldRejectRecoveryWithNonSuccessfulExecution() {
        LocalDateTime detectedAt = LocalDateTime.of(2026, 8, 23, 10, 0);
        mockApplication(1L);
        when(incidentMapper.selectByApplicationIdAndId(1L, 100L))
                .thenReturn(incident(100L, "PROCESSING", 10L, detectedAt));
        when(jobExecutionMapper.selectByApplicationIdAndExecutionId(1L, "execution-failed"))
                .thenReturn(execution(200L, 10L, "FAILED", detectedAt.plusMinutes(1)));

        assertConflict(() -> createService().recover(
                1L, 100L, new RecoverIncidentRequest("execution-failed")));
    }

    @Test
    void shouldRejectRecoveryWithExecutionStartedBeforeIncident() {
        LocalDateTime detectedAt = LocalDateTime.of(2026, 8, 23, 10, 0);
        mockApplication(1L);
        when(incidentMapper.selectByApplicationIdAndId(1L, 100L))
                .thenReturn(incident(100L, "PROCESSING", 10L, detectedAt));
        when(jobExecutionMapper.selectByApplicationIdAndExecutionId(1L, "old-execution"))
                .thenReturn(execution(200L, 10L, "SUCCESS", detectedAt.minusMinutes(1)));

        assertConflict(() -> createService().recover(
                1L, 100L, new RecoverIncidentRequest("old-execution")));
    }

    @Test
    void shouldRejectConcurrentRecovery() {
        LocalDateTime detectedAt = LocalDateTime.of(2026, 8, 23, 10, 0);
        mockApplication(1L);
        when(incidentMapper.selectByApplicationIdAndId(1L, 100L))
                .thenReturn(incident(100L, "PROCESSING", 10L, detectedAt));
        when(jobExecutionMapper.selectByApplicationIdAndExecutionId(1L, "execution-success"))
                .thenReturn(execution(200L, 10L, "SUCCESS", detectedAt.plusMinutes(1)));
        when(incidentMapper.recoverIfProcessing(
                eq(1L), eq(100L), eq(200L), any(LocalDateTime.class)))
                .thenReturn(0);

        assertConflict(() -> createService().recover(
                1L, 100L, new RecoverIncidentRequest("execution-success")));
    }

    @Test
    void shouldCloseRecoveredIncidentAndWriteAuditLog() {
        mockApplication(1L);
        when(incidentMapper.selectByApplicationIdAndId(1L, 100L))
                .thenReturn(incident(100L, "RECOVERED"));
        when(incidentMapper.closeIfRecovered(
                eq(1L), eq(100L), eq("恢复结果已人工确认"), any(LocalDateTime.class)))
                .thenReturn(1);

        IncidentCloseResponse response = createService().close(
                1L,
                100L,
                new CloseIncidentRequest(" 恢复结果已人工确认 "));

        assertThat(response.incidentId()).isEqualTo(100L);
        assertThat(response.previousStatus()).isEqualTo("RECOVERED");
        assertThat(response.status()).isEqualTo("CLOSED");
        assertThat(response.closeNote()).isEqualTo("恢复结果已人工确认");
        assertThat(response.closedAt()).isNotNull();
        verify(incidentOperationLogMapper).insert(
                eq(1L),
                eq(100L),
                eq("CLOSE"),
                eq("RECOVERED"),
                eq("CLOSED"),
                eq("恢复结果已人工确认"),
                eq(response.closedAt()));
    }

    @Test
    void shouldRejectClosingIncidentThatIsNotRecovered() {
        mockApplication(1L);
        when(incidentMapper.selectByApplicationIdAndId(1L, 100L))
                .thenReturn(incident(100L, "PROCESSING"));

        assertConflict(() -> createService().close(
                1L, 100L, new CloseIncidentRequest("尚未恢复")));

        verify(incidentMapper, never()).closeIfRecovered(any(), any(), any(), any());
        verify(incidentOperationLogMapper, never())
                .insert(any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    void shouldRejectConcurrentClose() {
        mockApplication(1L);
        when(incidentMapper.selectByApplicationIdAndId(1L, 100L))
                .thenReturn(incident(100L, "RECOVERED"));
        when(incidentMapper.closeIfRecovered(
                eq(1L), eq(100L), eq("恢复结果已人工确认"), any(LocalDateTime.class)))
                .thenReturn(0);

        assertConflict(() -> createService().close(
                1L, 100L, new CloseIncidentRequest("恢复结果已人工确认")));

        verify(incidentOperationLogMapper, never())
                .insert(any(), any(), any(), any(), any(), any(), any());
    }

    private void mockApplication(Long applicationId) {
        MonitoredApplication application = new MonitoredApplication();
        application.setId(applicationId);
        when(applicationMapper.selectById(applicationId)).thenReturn(application);
    }

    private Incident incident(Long incidentId, String status) {
        return incident(incidentId, status, null, null);
    }

    private Incident incident(Long incidentId,
                              String status,
                              Long jobId,
                              LocalDateTime detectedAt) {
        Incident incident = new Incident();
        incident.setId(incidentId);
        incident.setApplicationId(1L);
        incident.setJobId(jobId);
        incident.setStatus(status);
        incident.setDetectedAt(detectedAt);
        return incident;
    }

    private JobExecution execution(Long id,
                                   Long jobId,
                                   String status,
                                   LocalDateTime startedAt) {
        JobExecution execution = new JobExecution();
        execution.setId(id);
        execution.setApplicationId(1L);
        execution.setJobId(jobId);
        execution.setStatus(status);
        execution.setStartedAt(startedAt);
        return execution;
    }

    private void assertConflict(org.assertj.core.api.ThrowableAssert.ThrowingCallable callable) {
        assertThatThrownBy(callable)
                .isInstanceOf(ApiException.class)
                .satisfies(exception -> assertThat(((ApiException) exception).getStatus())
                        .isEqualTo(HttpStatus.CONFLICT));
    }

    private IncidentStatusService createService() {
        return new IncidentStatusService(
                applicationMapper,
                incidentMapper,
                jobExecutionMapper,
                incidentOperationLogMapper);
    }
}
