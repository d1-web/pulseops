package com.pulseops.incident.service;

import com.pulseops.incident.mapper.IncidentMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IncidentServiceTest {

    @Mock
    private IncidentMapper incidentMapper;

    @Test
    void shouldCreateMissingTimeoutIncidents() {
        LocalDateTime createdAt = LocalDateTime.of(2026, 8, 23, 10, 0, 0);
        when(incidentMapper.insertMissingTimeoutIncidents(createdAt)).thenReturn(2);

        int createdCount = new IncidentService(incidentMapper)
                .createMissingTimeoutIncidents(createdAt);

        assertThat(createdCount).isEqualTo(2);
        verify(incidentMapper).insertMissingTimeoutIncidents(createdAt);
    }

    @Test
    void shouldRejectMissingCreatedAt() {
        assertThatThrownBy(() -> new IncidentService(incidentMapper)
                .createMissingTimeoutIncidents(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("事故创建时间不能为空");

        verify(incidentMapper, never()).insertMissingTimeoutIncidents(null);
    }

    @Test
    void shouldCreateMissingMissedIncident() {
        LocalDateTime scheduledAt = LocalDateTime.of(2026, 8, 24, 10, 0);
        LocalDateTime createdAt = scheduledAt.plusSeconds(30);
        when(incidentMapper.insertMissingMissedIncident(10L, scheduledAt, createdAt))
                .thenReturn(1);

        int createdCount = new IncidentService(incidentMapper)
                .createMissingMissedIncident(10L, scheduledAt, createdAt);

        assertThat(createdCount).isEqualTo(1);
        verify(incidentMapper).insertMissingMissedIncident(10L, scheduledAt, createdAt);
    }

    @Test
    void shouldCreateMissingFailedIncident() {
        LocalDateTime createdAt = LocalDateTime.of(2026, 8, 24, 11, 0);
        when(incidentMapper.insertMissingFailedIncident(100L, createdAt)).thenReturn(1);

        int createdCount = new IncidentService(incidentMapper)
                .createMissingFailedIncident(100L, createdAt);

        assertThat(createdCount).isEqualTo(1);
        verify(incidentMapper).insertMissingFailedIncident(100L, createdAt);
    }

    @Test
    void shouldCreateMissingAbnormalIncident() {
        LocalDateTime createdAt = LocalDateTime.of(2026, 8, 24, 12, 0);
        when(incidentMapper.insertMissingAbnormalIncident(101L, createdAt)).thenReturn(1);

        int createdCount = new IncidentService(incidentMapper)
                .createMissingAbnormalIncident(101L, createdAt);

        assertThat(createdCount).isEqualTo(1);
        verify(incidentMapper).insertMissingAbnormalIncident(101L, createdAt);
    }
}
