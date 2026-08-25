package com.pulseops.job.service;

import com.pulseops.application.domain.MonitoredApplication;
import com.pulseops.application.mapper.ApplicationMapper;
import com.pulseops.common.exception.ApiException;
import com.pulseops.job.domain.MonitoredJob;
import com.pulseops.job.dto.CreateMonitoredJobRequest;
import com.pulseops.job.dto.MonitoredJobResponse;
import com.pulseops.job.mapper.MonitoredJobMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MonitoredJobServiceTest {

    @Mock
    private ApplicationMapper applicationMapper;

    @Mock
    private MonitoredJobMapper monitoredJobMapper;

    @Test
    void shouldCreateMonitoredJob() {
        MonitoredApplication application = new MonitoredApplication();
        application.setId(1L);
        when(applicationMapper.selectById(1L)).thenReturn(application);
        when(monitoredJobMapper.countByApplicationIdAndJobCode(1L, "daily-report")).thenReturn(0);
        when(monitoredJobMapper.insert(any(MonitoredJob.class))).thenAnswer(invocation -> {
            MonitoredJob job = invocation.getArgument(0);
            job.setId(10L);
            return 1;
        });

        MonitoredJobService service = new MonitoredJobService(applicationMapper, monitoredJobMapper);
        MonitoredJobResponse response = service.create(1L, new CreateMonitoredJobRequest(
                " daily-report ",
                " 每日统计报告 ",
                "0  0  2  *  *  ?",
                600,
                300,
                100L
        ));

        ArgumentCaptor<MonitoredJob> captor = ArgumentCaptor.forClass(MonitoredJob.class);
        verify(monitoredJobMapper).insert(captor.capture());
        MonitoredJob stored = captor.getValue();

        assertThat(response.id()).isEqualTo(10L);
        assertThat(stored.getJobCode()).isEqualTo("daily-report");
        assertThat(stored.getName()).isEqualTo("每日统计报告");
        assertThat(stored.getCronExpression()).isEqualTo("0 0 2 * * ?");
        assertThat(stored.getNextExpectedAt()).isNotNull();
        assertThat(stored.getMinExpectedCount()).isEqualTo(100L);
        assertThat(response.minExpectedCount()).isEqualTo(100L);
        assertThat(stored.getStatus()).isEqualTo("ENABLED");
    }

    @Test
    void shouldRejectInvalidCron() {
        MonitoredApplication application = new MonitoredApplication();
        application.setId(1L);
        when(applicationMapper.selectById(1L)).thenReturn(application);
        when(monitoredJobMapper.countByApplicationIdAndJobCode(1L, "daily-report")).thenReturn(0);

        MonitoredJobService service = new MonitoredJobService(applicationMapper, monitoredJobMapper);

        assertThatThrownBy(() -> service.create(1L, new CreateMonitoredJobRequest(
                "daily-report", "每日统计报告", "0 2 * * *", 600, 300, null
        )))
                .isInstanceOf(ApiException.class)
                .satisfies(exception -> assertThat(((ApiException) exception).getStatus())
                        .isEqualTo(HttpStatus.BAD_REQUEST));

        verify(monitoredJobMapper, never()).insert(any());
    }
}
