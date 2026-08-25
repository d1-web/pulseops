package com.pulseops.incident.service;

import com.github.pagehelper.Page;
import com.pulseops.application.domain.MonitoredApplication;
import com.pulseops.application.mapper.ApplicationMapper;
import com.pulseops.common.exception.ApiException;
import com.pulseops.incident.domain.Incident;
import com.pulseops.incident.dto.IncidentPageResponse;
import com.pulseops.incident.mapper.IncidentMapper;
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
class IncidentQueryServiceTest {

    @Mock
    private ApplicationMapper applicationMapper;

    @Mock
    private IncidentMapper incidentMapper;

    @Test
    void shouldReturnIncidentPage() {
        MonitoredApplication application = new MonitoredApplication();
        application.setId(1L);
        when(applicationMapper.selectById(1L)).thenReturn(application);

        LocalDateTime detectedAt = LocalDateTime.of(2026, 8, 23, 10, 0, 0);
        Incident incident = incident(
                100L, 10L, "execution-timeout", "TIMEOUT", "OPEN", detectedAt);
        Page<Incident> page = new Page<>(1, 10);
        page.setTotal(12L);
        page.add(incident);
        when(incidentMapper.selectByApplicationId(1L)).thenReturn(page);

        IncidentPageResponse response = createService()
                .listByApplication(1L, 1, 10);

        assertThat(response.total()).isEqualTo(12);
        assertThat(response.totalPages()).isEqualTo(2);
        assertThat(response.items()).hasSize(1);
        assertThat(response.items().getFirst().incidentId()).isEqualTo(100L);
        assertThat(response.items().getFirst().executionId()).isEqualTo("execution-timeout");
        assertThat(response.items().getFirst().status()).isEqualTo("OPEN");
    }

    @Test
    void shouldRejectMissingApplication() {
        when(applicationMapper.selectById(99L)).thenReturn(null);

        assertThatThrownBy(() -> createService().listByApplication(99L, 1, 10))
                .isInstanceOf(ApiException.class)
                .satisfies(exception -> assertThat(((ApiException) exception).getStatus())
                        .isEqualTo(HttpStatus.NOT_FOUND));

        verify(incidentMapper, never()).selectByApplicationId(99L);
    }

    @Test
    void shouldRejectInvalidPageSize() {
        assertThatThrownBy(() -> createService().listByApplication(1L, 1, 101))
                .isInstanceOf(ApiException.class)
                .satisfies(exception -> assertThat(((ApiException) exception).getStatus())
                        .isEqualTo(HttpStatus.BAD_REQUEST));

        verify(applicationMapper, never()).selectById(1L);
    }

    private Incident incident(Long id,
                              Long jobId,
                              String executionId,
                              String incidentType,
                              String status,
                              LocalDateTime detectedAt) {
        Incident incident = new Incident();
        incident.setId(id);
        incident.setApplicationId(1L);
        incident.setJobId(jobId);
        incident.setJobExecutionId(1000L);
        incident.setExecutionId(executionId);
        incident.setIncidentType(incidentType);
        incident.setStatus(status);
        incident.setTitle("任务执行超时：超时演示任务");
        incident.setSummary("执行超过最大允许时长 10 秒");
        incident.setDetectedAt(detectedAt);
        incident.setCreatedAt(detectedAt);
        return incident;
    }

    private IncidentQueryService createService() {
        return new IncidentQueryService(applicationMapper, incidentMapper);
    }
}
