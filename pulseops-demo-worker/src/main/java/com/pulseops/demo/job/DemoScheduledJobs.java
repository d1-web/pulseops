package com.pulseops.demo.job;

import com.pulseops.demo.client.PulseOpsClient;
import com.pulseops.demo.service.MonitoredJobRunner;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "demo.jobs", name = "enabled", havingValue = "true")
public class DemoScheduledJobs {

    private static final Logger log = LoggerFactory.getLogger(DemoScheduledJobs.class);

    private final MonitoredJobRunner monitoredJobRunner;
    private final PulseOpsClient pulseOpsClient;
    private final String successJobCode;
    private final String failJobCode;
    private final String timeoutJobCode;

    public DemoScheduledJobs(
            MonitoredJobRunner monitoredJobRunner,
            PulseOpsClient pulseOpsClient,
            @Value("${demo.jobs.success.job-code}") String successJobCode,
            @Value("${demo.jobs.fail.job-code}") String failJobCode,
            @Value("${demo.jobs.timeout.job-code}") String timeoutJobCode) {
        this.monitoredJobRunner = monitoredJobRunner;
        this.pulseOpsClient = pulseOpsClient;
        this.successJobCode = successJobCode;
        this.failJobCode = failJobCode;
        this.timeoutJobCode = timeoutJobCode;
    }

    @Scheduled(cron = "${demo.jobs.success.cron}")
    public void runSuccessJob() {
        monitoredJobRunner.run(successJobCode, () -> {
            log.info("开始执行正常演示任务");
            sleep(1500);
            log.info("正常演示任务执行完成");
        });
    }

    @Scheduled(cron = "${demo.jobs.fail.cron}")
    public void runFailJob() {
        monitoredJobRunner.run(failJobCode, () -> {
            log.info("开始执行失败演示任务");
            throw new IllegalStateException("模拟数据库连接超时");
        });
    }

    @Scheduled(cron = "${demo.jobs.timeout.cron}")
    public void runTimeoutJob() {
        log.info("开始模拟超时任务，只上报 start，不上报 success/fail");
        pulseOpsClient.tryStart(timeoutJobCode);
    }

    private void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("演示任务被中断", exception);
        }
    }
}
