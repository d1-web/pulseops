package com.pulseops.execution.scheduler;

import com.pulseops.execution.dto.MissedScanResult;
import com.pulseops.execution.service.ExecutionMissedService;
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
class ExecutionMissedScannerTest {

    @Mock
    private ExecutionMissedService executionMissedService;

    @Test
    void shouldTriggerMissedDetectionWithCurrentTime() {
        when(executionMissedService.detectMissedExecutions(any(LocalDateTime.class)))
                .thenReturn(new MissedScanResult(0, 1, 1));
        LocalDateTime beforeScan = LocalDateTime.now();

        new ExecutionMissedScanner(executionMissedService).scan();

        LocalDateTime afterScan = LocalDateTime.now();
        ArgumentCaptor<LocalDateTime> captor = ArgumentCaptor.forClass(LocalDateTime.class);
        verify(executionMissedService).detectMissedExecutions(captor.capture());
        assertThat(captor.getValue()).isBetween(beforeScan, afterScan);
    }
}
