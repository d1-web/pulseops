package com.pulseops.starter.aop;

import com.pulseops.starter.annotation.PulseMonitoredJob;
import com.pulseops.starter.client.PulseOpsReporterClient;
import org.aspectj.lang.ProceedingJoinPoint;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PulseMonitoredJobAspectTest {

    @Test
    void shouldReportStartAndSuccessAroundBusinessMethod() throws Throwable {
        PulseOpsReporterClient client = mock(PulseOpsReporterClient.class);
        ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
        PulseMonitoredJob annotation = mock(PulseMonitoredJob.class);
        when(annotation.code()).thenReturn("daily-report");
        when(client.tryStart("daily-report")).thenReturn(Optional.of("execution-1"));
        when(joinPoint.proceed()).thenReturn("business-result");

        Object result = new PulseMonitoredJobAspect(client)
                .reportExecution(joinPoint, annotation);

        assertThat(result).isEqualTo("business-result");
        verify(client).tryStart("daily-report");
        verify(client).trySuccess("execution-1");
        verify(client, never()).tryFail(org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void shouldReportFailureAndRethrowOriginalException() throws Throwable {
        PulseOpsReporterClient client = mock(PulseOpsReporterClient.class);
        ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
        PulseMonitoredJob annotation = mock(PulseMonitoredJob.class);
        IllegalStateException businessException = new IllegalStateException("数据库连接失败");
        when(annotation.code()).thenReturn("daily-report");
        when(client.tryStart("daily-report")).thenReturn(Optional.of("execution-2"));
        when(joinPoint.proceed()).thenThrow(businessException);

        assertThatThrownBy(() -> new PulseMonitoredJobAspect(client)
                .reportExecution(joinPoint, annotation))
                .isSameAs(businessException);

        verify(client).tryFail("execution-2", "数据库连接失败");
        verify(client, never()).trySuccess(org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void shouldStillRunBusinessWhenStartReportingFails() throws Throwable {
        PulseOpsReporterClient client = mock(PulseOpsReporterClient.class);
        ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
        PulseMonitoredJob annotation = mock(PulseMonitoredJob.class);
        when(annotation.code()).thenReturn("daily-report");
        when(client.tryStart("daily-report")).thenReturn(Optional.empty());
        when(joinPoint.proceed()).thenReturn(42);

        Object result = new PulseMonitoredJobAspect(client)
                .reportExecution(joinPoint, annotation);

        assertThat(result).isEqualTo(42);
        verify(joinPoint).proceed();
        verify(client, never()).trySuccess(org.mockito.ArgumentMatchers.anyString());
        verify(client, never()).tryFail(org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyString());
    }
}
