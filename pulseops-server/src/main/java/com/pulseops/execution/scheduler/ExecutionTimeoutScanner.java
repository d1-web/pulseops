package com.pulseops.execution.scheduler;

import com.pulseops.execution.dto.TimeoutScanResult;
import com.pulseops.execution.service.ExecutionTimeoutService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class ExecutionTimeoutScanner {

    private static final Logger log = LoggerFactory.getLogger(ExecutionTimeoutScanner.class);

    private final ExecutionTimeoutService executionTimeoutService;

    public ExecutionTimeoutScanner(ExecutionTimeoutService executionTimeoutService) {
        this.executionTimeoutService = executionTimeoutService;
    }

    @Scheduled(
            fixedDelayString = "${pulseops.timeout.scan-interval-ms:5000}",
            initialDelayString = "${pulseops.timeout.initial-delay-ms:5000}"
    )
    public void scan() {
        TimeoutScanResult result = executionTimeoutService.detectTimeouts(LocalDateTime.now());
        if (result.timedOutExecutions() > 0 || result.createdIncidents() > 0) {
            log.info("本轮超时扫描更新 {} 条 TIMEOUT 执行记录，创建 {} 条 OPEN 事故",
                    result.timedOutExecutions(), result.createdIncidents());
        }
    }
}
