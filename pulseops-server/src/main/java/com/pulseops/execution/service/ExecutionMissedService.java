package com.pulseops.execution.service;

import com.pulseops.execution.dto.MissedScanResult;
import com.pulseops.execution.mapper.JobExecutionMapper;
import com.pulseops.incident.service.IncidentService;
import com.pulseops.job.domain.MonitoredJob;
import com.pulseops.job.mapper.MonitoredJobMapper;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
public class ExecutionMissedService {

    private static final int MAX_OCCURRENCES_PER_JOB_PER_SCAN = 100;

    private final MonitoredJobMapper monitoredJobMapper;
    private final JobExecutionMapper jobExecutionMapper;
    private final IncidentService incidentService;

    public ExecutionMissedService(MonitoredJobMapper monitoredJobMapper,
                                  JobExecutionMapper jobExecutionMapper,
                                  IncidentService incidentService) {
        this.monitoredJobMapper = monitoredJobMapper;
        this.jobExecutionMapper = jobExecutionMapper;
        this.incidentService = incidentService;
    }

    @Transactional
    public MissedScanResult detectMissedExecutions(LocalDateTime detectedAt) {
        Objects.requireNonNull(detectedAt, "漏跑检测时间不能为空");
        List<MonitoredJob> jobs = monitoredJobMapper.selectEnabledForMissedScan();

        int initializedJobs = 0;
        int missedExecutions = 0;
        int createdIncidents = 0;

        for (MonitoredJob job : jobs) {
            CronExpression cron = CronExpression.parse(job.getCronExpression());
            LocalDateTime expectedAt = job.getNextExpectedAt();

            if (expectedAt == null) {
                LocalDateTime nextExpectedAt = cron.next(detectedAt);
                if (nextExpectedAt != null) {
                    initializedJobs += monitoredJobMapper.initializeNextExpectedAtIfMissing(
                            job.getId(), nextExpectedAt, detectedAt);
                }
                continue;
            }

            int processedOccurrences = 0;
            while (!expectedAt.plusSeconds(job.getGraceSeconds()).isAfter(detectedAt)
                    && processedOccurrences < MAX_OCCURRENCES_PER_JOB_PER_SCAN) {
                LocalDateTime nextExpectedAt = cron.next(expectedAt);
                if (nextExpectedAt == null) {
                    break;
                }
                LocalDateTime deadlineAt = expectedAt.plusSeconds(job.getGraceSeconds());
                String failureMessage = "任务预期在 " + expectedAt
                        + " 开始，但超过宽限时间 " + job.getGraceSeconds()
                        + " 秒仍未收到 start 上报";

                missedExecutions += jobExecutionMapper.insertMissedExecutionIfNoStart(
                        UUID.randomUUID().toString(),
                        job.getApplicationId(),
                        job.getId(),
                        expectedAt,
                        nextExpectedAt,
                        deadlineAt,
                        detectedAt,
                        failureMessage);
                createdIncidents += incidentService.createMissingMissedIncident(
                        job.getId(), expectedAt, detectedAt);

                int advancedRows = monitoredJobMapper.advanceNextExpectedAt(
                        job.getId(), expectedAt, nextExpectedAt, detectedAt);
                if (advancedRows != 1) {
                    break;
                }

                expectedAt = nextExpectedAt;
                processedOccurrences++;
            }
        }

        return new MissedScanResult(initializedJobs, missedExecutions, createdIncidents);
    }
}
