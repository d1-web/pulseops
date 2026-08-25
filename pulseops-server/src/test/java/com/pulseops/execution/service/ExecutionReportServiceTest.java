package com.pulseops.execution.service;

import com.pulseops.application.domain.MonitoredApplication;
import com.pulseops.application.mapper.ApplicationMapper;
import com.pulseops.application.service.IntegrationKeyService;
import com.pulseops.common.exception.ApiException;
import com.pulseops.execution.domain.JobExecution;
import com.pulseops.execution.dto.FailExecutionRequest;
import com.pulseops.execution.dto.FinishExecutionResponse;
import com.pulseops.execution.dto.StartExecutionRequest;
import com.pulseops.execution.dto.StartExecutionResponse;
import com.pulseops.execution.dto.SuccessExecutionRequest;
import com.pulseops.execution.mapper.JobExecutionMapper;
import com.pulseops.job.domain.MonitoredJob;
import com.pulseops.job.mapper.MonitoredJobMapper;
import com.pulseops.incident.service.IncidentService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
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
class ExecutionReportServiceTest {

    @Mock
    private ApplicationMapper applicationMapper;

    @Mock
    private MonitoredJobMapper monitoredJobMapper;

    @Mock
    private JobExecutionMapper jobExecutionMapper;

    @Mock
    private IncidentService incidentService;

    private final IntegrationKeyService integrationKeyService = new IntegrationKeyService();

    @Test
    void shouldCreateRunningExecution() {
        String integrationKey = "pls_test-key";
        String keyHash = integrationKeyService.hash(integrationKey);

        MonitoredApplication application = new MonitoredApplication();
        application.setId(1L);
        application.setStatus("ENABLED");
        when(applicationMapper.selectByIntegrationKeyHash(keyHash)).thenReturn(application);

        MonitoredJob job = new MonitoredJob();
        job.setId(10L);
        job.setApplicationId(1L);
        job.setJobCode("daily-report");
        job.setStatus("ENABLED");
        when(monitoredJobMapper.selectByApplicationIdAndJobCode(1L, "daily-report")).thenReturn(job);
        when(jobExecutionMapper.insert(any(JobExecution.class))).thenAnswer(invocation -> {
            JobExecution execution = invocation.getArgument(0);
            execution.setId(100L);
            return 1;
        });

        ExecutionReportService service = new ExecutionReportService(
                applicationMapper, integrationKeyService, monitoredJobMapper, jobExecutionMapper,
                incidentService);
        StartExecutionResponse response = service.start(
                "Bearer " + integrationKey,
                new StartExecutionRequest(" daily-report "));

        ArgumentCaptor<JobExecution> captor = ArgumentCaptor.forClass(JobExecution.class);
        verify(jobExecutionMapper).insert(captor.capture());
        JobExecution stored = captor.getValue();

        assertThat(response.executionId()).isNotBlank();
        assertThat(response.jobCode()).isEqualTo("daily-report");
        assertThat(response.status()).isEqualTo("RUNNING");
        assertThat(stored.getApplicationId()).isEqualTo(1L);
        assertThat(stored.getJobId()).isEqualTo(10L);
        assertThat(stored.getStartedAt()).isNotNull();
    }

    @Test
    void shouldRejectMissingBearerToken() {
        ExecutionReportService service = new ExecutionReportService(
                applicationMapper, integrationKeyService, monitoredJobMapper, jobExecutionMapper,
                incidentService);

        assertThatThrownBy(() -> service.start(null, new StartExecutionRequest("daily-report")))
                .isInstanceOf(ApiException.class)
                .satisfies(exception -> assertThat(((ApiException) exception).getStatus())
                        .isEqualTo(HttpStatus.UNAUTHORIZED));

        verify(jobExecutionMapper, never()).insert(any());
    }

    @Test
    void shouldMarkRunningExecutionAsSuccess() {
        String integrationKey = "pls_test-key";
        mockEnabledApplication(integrationKey, 1L);

        JobExecution execution = runningExecution("execution-1", 1L);
        when(jobExecutionMapper.selectByApplicationIdAndExecutionId(1L, "execution-1"))
                .thenReturn(execution);
        mockJobForExecution(1L, 10L, null);
        when(jobExecutionMapper.finishIfRunning(
                eq(1L), eq("execution-1"), eq("SUCCESS"), any(LocalDateTime.class),
                isNull(), isNull()))
                .thenReturn(1);

        ExecutionReportService service = createService();
        FinishExecutionResponse response = service.success(
                "Bearer " + integrationKey, " execution-1 ", null);

        assertThat(response.executionId()).isEqualTo("execution-1");
        assertThat(response.status()).isEqualTo("SUCCESS");
        assertThat(response.finishedAt()).isNotNull();
        assertThat(response.failureMessage()).isNull();
        assertThat(response.actualCount()).isNull();
        verify(incidentService, never()).createMissingFailedIncident(any(), any());
        verify(incidentService, never()).createMissingAbnormalIncident(any(), any());
    }

    @Test
    void shouldMarkRunningExecutionAsFailed() {
        String integrationKey = "pls_test-key";
        mockEnabledApplication(integrationKey, 1L);

        JobExecution execution = runningExecution("execution-2", 1L);
        when(jobExecutionMapper.selectByApplicationIdAndExecutionId(1L, "execution-2"))
                .thenReturn(execution);
        when(jobExecutionMapper.finishIfRunning(
                eq(1L), eq("execution-2"), eq("FAILED"), any(LocalDateTime.class),
                eq("数据库连接超时"), isNull()))
                .thenReturn(1);

        ExecutionReportService service = createService();
        FinishExecutionResponse response = service.fail(
                "Bearer " + integrationKey,
                "execution-2",
                new FailExecutionRequest(" 数据库连接超时 "));

        assertThat(response.executionId()).isEqualTo("execution-2");
        assertThat(response.status()).isEqualTo("FAILED");
        assertThat(response.finishedAt()).isNotNull();
        assertThat(response.failureMessage()).isEqualTo("数据库连接超时");
        verify(incidentService).createMissingFailedIncident(100L, response.finishedAt());
    }

    @Test
    void shouldMarkSuccessfulExecutionAsAbnormalWhenCountIsBelowMinimum() {
        String integrationKey = "pls_test-key";
        mockEnabledApplication(integrationKey, 1L);

        JobExecution execution = runningExecution("execution-abnormal", 1L);
        when(jobExecutionMapper.selectByApplicationIdAndExecutionId(1L, "execution-abnormal"))
                .thenReturn(execution);
        mockJobForExecution(1L, 10L, 100L);
        when(jobExecutionMapper.finishIfRunning(
                eq(1L), eq("execution-abnormal"), eq("ABNORMAL"),
                any(LocalDateTime.class),
                eq("实际处理数量 80，低于最低期望数量 100"), eq(80L)))
                .thenReturn(1);

        FinishExecutionResponse response = createService().success(
                "Bearer " + integrationKey,
                "execution-abnormal",
                new SuccessExecutionRequest(80L));

        assertThat(response.status()).isEqualTo("ABNORMAL");
        assertThat(response.actualCount()).isEqualTo(80L);
        assertThat(response.failureMessage())
                .isEqualTo("实际处理数量 80，低于最低期望数量 100");
        verify(incidentService).createMissingAbnormalIncident(100L, response.finishedAt());
    }

    @Test
    void shouldKeepSuccessWhenCountMeetsMinimum() {
        String integrationKey = "pls_test-key";
        mockEnabledApplication(integrationKey, 1L);

        JobExecution execution = runningExecution("execution-count-success", 1L);
        when(jobExecutionMapper.selectByApplicationIdAndExecutionId(
                1L, "execution-count-success")).thenReturn(execution);
        mockJobForExecution(1L, 10L, 100L);
        when(jobExecutionMapper.finishIfRunning(
                eq(1L), eq("execution-count-success"), eq("SUCCESS"),
                any(LocalDateTime.class), isNull(), eq(120L)))
                .thenReturn(1);

        FinishExecutionResponse response = createService().success(
                "Bearer " + integrationKey,
                "execution-count-success",
                new SuccessExecutionRequest(120L));

        assertThat(response.status()).isEqualTo("SUCCESS");
        assertThat(response.actualCount()).isEqualTo(120L);
        assertThat(response.failureMessage()).isNull();
        verify(incidentService, never()).createMissingAbnormalIncident(any(), any());
    }

    @Test
    void shouldRequireActualCountWhenJobHasCountAssertion() {
        String integrationKey = "pls_test-key";
        mockEnabledApplication(integrationKey, 1L);

        JobExecution execution = runningExecution("execution-no-count", 1L);
        when(jobExecutionMapper.selectByApplicationIdAndExecutionId(1L, "execution-no-count"))
                .thenReturn(execution);
        mockJobForExecution(1L, 10L, 100L);

        assertThatThrownBy(() -> createService().success(
                "Bearer " + integrationKey, "execution-no-count", null))
                .isInstanceOf(ApiException.class)
                .satisfies(exception -> assertThat(((ApiException) exception).getStatus())
                        .isEqualTo(HttpStatus.BAD_REQUEST));

        verify(jobExecutionMapper, never()).finishIfRunning(
                any(), any(), any(), any(), any(), any());
        verify(incidentService, never()).createMissingAbnormalIncident(any(), any());
    }

    @Test
    void shouldRejectFinishingAnExecutionTwice() {
        String integrationKey = "pls_test-key";
        mockEnabledApplication(integrationKey, 1L);

        JobExecution execution = runningExecution("execution-3", 1L);
        execution.setStatus("SUCCESS");
        when(jobExecutionMapper.selectByApplicationIdAndExecutionId(1L, "execution-3"))
                .thenReturn(execution);

        ExecutionReportService service = createService();

        assertThatThrownBy(() -> service.success(
                "Bearer " + integrationKey, "execution-3", null))
                .isInstanceOf(ApiException.class)
                .satisfies(exception -> assertThat(((ApiException) exception).getStatus())
                        .isEqualTo(HttpStatus.CONFLICT));

        verify(jobExecutionMapper, never()).finishIfRunning(
                any(), any(), any(), any(), any(), any());
    }

    @Test
    void shouldRejectExecutionOwnedByAnotherApplication() {
        String integrationKey = "pls_test-key";
        mockEnabledApplication(integrationKey, 1L);
        when(jobExecutionMapper.selectByApplicationIdAndExecutionId(1L, "execution-other"))
                .thenReturn(null);

        ExecutionReportService service = createService();

        assertThatThrownBy(() -> service.success(
                "Bearer " + integrationKey, "execution-other", null))
                .isInstanceOf(ApiException.class)
                .satisfies(exception -> assertThat(((ApiException) exception).getStatus())
                        .isEqualTo(HttpStatus.NOT_FOUND));
    }

    private void mockEnabledApplication(String integrationKey, Long applicationId) {
        MonitoredApplication application = new MonitoredApplication();
        application.setId(applicationId);
        application.setStatus("ENABLED");
        when(applicationMapper.selectByIntegrationKeyHash(integrationKeyService.hash(integrationKey)))
                .thenReturn(application);
    }

    private JobExecution runningExecution(String executionId, Long applicationId) {
        JobExecution execution = new JobExecution();
        execution.setId(100L);
        execution.setExecutionId(executionId);
        execution.setApplicationId(applicationId);
        execution.setJobId(10L);
        execution.setStatus("RUNNING");
        execution.setStartedAt(LocalDateTime.now().minusSeconds(5));
        return execution;
    }

    private void mockJobForExecution(Long applicationId, Long jobId, Long minExpectedCount) {
        MonitoredJob job = new MonitoredJob();
        job.setId(jobId);
        job.setApplicationId(applicationId);
        job.setMinExpectedCount(minExpectedCount);
        when(monitoredJobMapper.selectByApplicationIdAndId(applicationId, jobId))
                .thenReturn(job);
    }

    private ExecutionReportService createService() {
        return new ExecutionReportService(
                applicationMapper, integrationKeyService, monitoredJobMapper, jobExecutionMapper,
                incidentService);
    }
}
