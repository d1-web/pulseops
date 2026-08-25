package com.pulseops.demo.job;

import com.pulseops.demo.client.PulseOpsClient;
import com.pulseops.demo.service.MonitoredJobRunner;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DemoScheduledJobsTest {

    @Mock
    private MonitoredJobRunner monitoredJobRunner;

    @Mock
    private PulseOpsClient pulseOpsClient;

    @Test
    void timeoutJobShouldOnlyReportStart() {
        when(pulseOpsClient.tryStart("timeout-demo-job"))
                .thenReturn(Optional.of("execution-timeout"));
        DemoScheduledJobs jobs = new DemoScheduledJobs(
                monitoredJobRunner,
                pulseOpsClient,
                "success-demo-job",
                "fail-demo-job",
                "timeout-demo-job");

        jobs.runTimeoutJob();

        verify(pulseOpsClient).tryStart("timeout-demo-job");
        verify(pulseOpsClient, never()).trySuccess("execution-timeout");
        verify(pulseOpsClient, never()).tryFail(
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyString());
    }
}
