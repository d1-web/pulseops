package com.pulseops.execution.service;

import com.github.pagehelper.Page;
import com.pulseops.application.domain.MonitoredApplication;
import com.pulseops.application.mapper.ApplicationMapper;
import com.pulseops.common.exception.ApiException;
import com.pulseops.execution.domain.JobExecution;
import com.pulseops.execution.dto.ExecutionPageResponse;
import com.pulseops.execution.mapper.JobExecutionMapper;
import com.pulseops.job.domain.MonitoredJob;
import com.pulseops.job.mapper.MonitoredJobMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExecutionQueryServiceTest {

    @Mock
    private ApplicationMapper applicationMapper;

    @Mock
    private MonitoredJobMapper monitoredJobMapper;

    @Mock
    private JobExecutionMapper jobExecutionMapper;

    @Test
    void shouldReturnExecutionPage() {
        MonitoredApplication application = new MonitoredApplication();
        application.setId(1L);
        when(applicationMapper.selectById(1L)).thenReturn(application);

        MonitoredJob job = new MonitoredJob();
        job.setId(10L);
        job.setApplicationId(1L);
        when(monitoredJobMapper.selectByApplicationIdAndId(1L, 10L)).thenReturn(job);

        LocalDateTime startedAt = LocalDateTime.of(2026, 8, 21, 10, 0, 0);
        JobExecution success = execution(
                "execution-success", "SUCCESS", startedAt, startedAt.plusSeconds(3), null);
        JobExecution failed = execution(
                "execution-failed", "FAILED", startedAt.minusMinutes(1),
                startedAt.minusMinutes(1).plusNanos(500_000_000), "数据库连接超时");

        Page<JobExecution> page = new Page<>(1, 10);
        page.setTotal(12L);
        page.add(success);
        page.add(failed);
        when(jobExecutionMapper.selectByApplicationIdAndJobId(1L, 10L)).thenReturn(page);

        ExecutionPageResponse response = createService().listByJob(1L, 10L, 1, 10);

        assertThat(response.total()).isEqualTo(12);
        assertThat(response.pageNum()).isEqualTo(1);
        assertThat(response.pageSize()).isEqualTo(10);
        assertThat(response.totalPages()).isEqualTo(2);
        assertThat(response.items()).hasSize(2);
        assertThat(response.items().get(0).durationMs()).isEqualTo(3000L);
        assertThat(response.items().get(1).failureMessage()).isEqualTo("数据库连接超时");
    }

    @Test
    void shouldReturnEmptySecondPage() {
        MonitoredApplication application = new MonitoredApplication();
        application.setId(1L);
        when(applicationMapper.selectById(1L)).thenReturn(application);

        MonitoredJob job = new MonitoredJob();
        job.setId(10L);
        when(monitoredJobMapper.selectByApplicationIdAndId(1L, 10L)).thenReturn(job);
        Page<JobExecution> page = new Page<>(2, 10);
        page.setTotal(0L);
        when(jobExecutionMapper.selectByApplicationIdAndJobId(1L, 10L)).thenReturn(page);

        ExecutionPageResponse response = createService().listByJob(1L, 10L, 2, 10);

        assertThat(response.items()).isEmpty();
        assertThat(response.totalPages()).isZero();
        verify(jobExecutionMapper).selectByApplicationIdAndJobId(1L, 10L);
    }

    @Test
    void shouldReturnMissedExecutionWithoutDuration() {
        MonitoredApplication application = new MonitoredApplication();
        application.setId(1L);
        when(applicationMapper.selectById(1L)).thenReturn(application);

        MonitoredJob job = new MonitoredJob();
        job.setId(10L);
        when(monitoredJobMapper.selectByApplicationIdAndId(1L, 10L)).thenReturn(job);

        LocalDateTime scheduledAt = LocalDateTime.of(2026, 8, 24, 10, 0);
        JobExecution missed = execution(
                "execution-missed", "MISSED", null, scheduledAt.plusSeconds(30),
                "超过宽限时间仍未收到 start 上报");
        missed.setScheduledAt(scheduledAt);
        Page<JobExecution> page = new Page<>(1, 10);
        page.add(missed);
        when(jobExecutionMapper.selectByApplicationIdAndJobId(1L, 10L)).thenReturn(page);

        ExecutionPageResponse response = createService().listByJob(1L, 10L, 1, 10);

        assertThat(response.items().getFirst().status()).isEqualTo("MISSED");
        assertThat(response.items().getFirst().scheduledAt()).isEqualTo(scheduledAt);
        assertThat(response.items().getFirst().startedAt()).isNull();
        assertThat(response.items().getFirst().durationMs()).isNull();
    }

    @Test
    void shouldRejectJobOutsideApplication() {
        MonitoredApplication application = new MonitoredApplication();
        application.setId(1L);
        when(applicationMapper.selectById(1L)).thenReturn(application);
        when(monitoredJobMapper.selectByApplicationIdAndId(1L, 99L)).thenReturn(null);

        assertThatThrownBy(() -> createService().listByJob(1L, 99L, 1, 10))
                .isInstanceOf(ApiException.class)
                .satisfies(exception -> assertThat(((ApiException) exception).getStatus())
                        .isEqualTo(HttpStatus.NOT_FOUND));

        verify(jobExecutionMapper, never()).selectByApplicationIdAndJobId(1L, 99L);
    }

    @Test
    void shouldRejectInvalidPageSize() {
        assertThatThrownBy(() -> createService().listByJob(1L, 10L, 1, 101))
                .isInstanceOf(ApiException.class)
                .satisfies(exception -> assertThat(((ApiException) exception).getStatus())
                        .isEqualTo(HttpStatus.BAD_REQUEST));

        verify(applicationMapper, never()).selectById(1L);
    }

    private JobExecution execution(String executionId,
                                   String status,
                                   LocalDateTime startedAt,
                                   LocalDateTime finishedAt,
                                   String failureMessage) {
        JobExecution execution = new JobExecution();
        execution.setExecutionId(executionId);
        execution.setStatus(status);
        execution.setStartedAt(startedAt);
        execution.setFinishedAt(finishedAt);
        execution.setFailureMessage(failureMessage);
        return execution;
    }

    private ExecutionQueryService createService() {
        return new ExecutionQueryService(
                applicationMapper, monitoredJobMapper, jobExecutionMapper);
    }
}
