package com.pulseops.demo.service;

import com.pulseops.demo.client.PulseOpsClient;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MonitoredJobRunnerTest {

    @Mock
    private PulseOpsClient pulseOpsClient;

    @Test
    void shouldReportSuccessAfterBusinessCompletes() {
        when(pulseOpsClient.tryStart("success-demo-job"))
                .thenReturn(Optional.of("execution-1"));
        AtomicBoolean businessExecuted = new AtomicBoolean(false);

        new MonitoredJobRunner(pulseOpsClient).run(
                "success-demo-job", () -> businessExecuted.set(true));

        assertThat(businessExecuted).isTrue();
        verify(pulseOpsClient).trySuccess("execution-1");
        verify(pulseOpsClient, never()).tryFail(
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void shouldReportFailureAndRethrowBusinessException() {
        when(pulseOpsClient.tryStart("fail-demo-job"))
                .thenReturn(Optional.of("execution-2"));
        MonitoredJobRunner runner = new MonitoredJobRunner(pulseOpsClient);

        assertThatThrownBy(() -> runner.run("fail-demo-job", () -> {
            throw new IllegalStateException("数据库连接超时");
        }))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("数据库连接超时");

        verify(pulseOpsClient).tryFail("execution-2", "数据库连接超时");
        verify(pulseOpsClient, never()).trySuccess("execution-2");
    }

    @Test
    void shouldContinueBusinessWhenStartReportFails() {
        when(pulseOpsClient.tryStart("success-demo-job"))
                .thenReturn(Optional.empty());
        AtomicBoolean businessExecuted = new AtomicBoolean(false);

        new MonitoredJobRunner(pulseOpsClient).run(
                "success-demo-job", () -> businessExecuted.set(true));

        assertThat(businessExecuted).isTrue();
        verify(pulseOpsClient, never()).trySuccess(
                org.mockito.ArgumentMatchers.anyString());
        verify(pulseOpsClient, never()).tryFail(
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyString());
    }
}
