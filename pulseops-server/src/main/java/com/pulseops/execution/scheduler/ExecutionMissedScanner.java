package com.pulseops.execution.scheduler;

import com.pulseops.execution.dto.MissedScanResult;
import com.pulseops.execution.service.ExecutionMissedService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class ExecutionMissedScanner {

    private static final Logger log = LoggerFactory.getLogger(ExecutionMissedScanner.class);

    private final ExecutionMissedService executionMissedService;

    public ExecutionMissedScanner(ExecutionMissedService executionMissedService) {
        this.executionMissedService = executionMissedService;
    }

    @Scheduled(
            fixedDelayString = "${pulseops.missed.scan-interval-ms:5000}",
            initialDelayString = "${pulseops.missed.initial-delay-ms:5000}"
    )
    public void scan() {
        MissedScanResult result = executionMissedService.detectMissedExecutions(LocalDateTime.now());
        if (result.initializedJobs() > 0
                || result.missedExecutions() > 0
                || result.createdIncidents() > 0) {
            log.info(
                    "本轮漏跑扫描初始化 {} 个任务，创建 {} 条 MISSED 执行记录和 {} 条 OPEN 事故",
                    result.initializedJobs(),
                    result.missedExecutions(),
                    result.createdIncidents());
        }
    }
}
