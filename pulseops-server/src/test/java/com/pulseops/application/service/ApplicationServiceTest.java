package com.pulseops.application.service;

import com.pulseops.application.domain.MonitoredApplication;
import com.pulseops.application.dto.ApplicationResponse;
import com.pulseops.application.dto.CreateApplicationRequest;
import com.pulseops.application.mapper.ApplicationMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ApplicationServiceTest {

    @Mock
    private ApplicationMapper applicationMapper;

    @Test
    void shouldCreateApplicationAndOnlyStoreKeyHash() {
        IntegrationKeyService integrationKeyService = new IntegrationKeyService();
        ApplicationService applicationService = new ApplicationService(applicationMapper, integrationKeyService);

        when(applicationMapper.insert(any(MonitoredApplication.class))).thenAnswer(invocation -> {
            MonitoredApplication application = invocation.getArgument(0);
            application.setId(1L);
            return 1;
        });

        ApplicationResponse response = applicationService.create(
                new CreateApplicationRequest(" demo-worker ", " 演示任务应用 ")
        );

        ArgumentCaptor<MonitoredApplication> captor = ArgumentCaptor.forClass(MonitoredApplication.class);
        org.mockito.Mockito.verify(applicationMapper).insert(captor.capture());
        MonitoredApplication stored = captor.getValue();

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.name()).isEqualTo("demo-worker");
        assertThat(response.integrationKey()).startsWith("pls_");
        assertThat(stored.getIntegrationKeyHash()).hasSize(64);
        assertThat(stored.getIntegrationKeyHash()).isNotEqualTo(response.integrationKey());
        assertThat(stored.getKeyPrefix()).isEqualTo(response.integrationKey().substring(0, 12));
        assertThat(stored.getStatus()).isEqualTo("ENABLED");
    }
}
