package com.pulseops.execution.scheduler;

import com.pulseops.execution.dto.TimeoutScanResult;
import com.pulseops.execution.service.ExecutionTimeoutService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExecutionTimeoutScannerTest {

    @Mock
    private ExecutionTimeoutService executionTimeoutService;

    @Test
    void shouldTriggerTimeoutDetectionWithCurrentTime() {
        when(executionTimeoutService.detectTimeouts(any(LocalDateTime.class)))
                .thenReturn(new TimeoutScanResult(1, 1));
        LocalDateTime beforeScan = LocalDateTime.now();

        new ExecutionTimeoutScanner(executionTimeoutService).scan();

        LocalDateTime afterScan = LocalDateTime.now();
        ArgumentCaptor<LocalDateTime> captor = ArgumentCaptor.forClass(LocalDateTime.class);
        verify(executionTimeoutService).detectTimeouts(captor.capture());
        assertThat(captor.getValue()).isBetween(beforeScan, afterScan);
    }
}
