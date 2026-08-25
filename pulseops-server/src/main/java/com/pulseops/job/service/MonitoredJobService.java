package com.pulseops.job.service;

import com.pulseops.application.mapper.ApplicationMapper;
import com.pulseops.common.exception.ApiException;
import com.pulseops.job.domain.MonitoredJob;
import com.pulseops.job.dto.CreateMonitoredJobRequest;
import com.pulseops.job.dto.MonitoredJobResponse;
import com.pulseops.job.mapper.MonitoredJobMapper;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class MonitoredJobService {

    private static final String ENABLED = "ENABLED";

    private final ApplicationMapper applicationMapper;
    private final MonitoredJobMapper monitoredJobMapper;

    public MonitoredJobService(ApplicationMapper applicationMapper,
                               MonitoredJobMapper monitoredJobMapper) {
        this.applicationMapper = applicationMapper;
        this.monitoredJobMapper = monitoredJobMapper;
    }

    @Transactional
    public MonitoredJobResponse create(Long applicationId, CreateMonitoredJobRequest request) {
        if (applicationMapper.selectById(applicationId) == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "接入应用不存在");
        }

        String jobCode = request.jobCode().trim();
        if (monitoredJobMapper.countByApplicationIdAndJobCode(applicationId, jobCode) > 0) {
            throw new ApiException(HttpStatus.CONFLICT, "同一应用下任务编码不能重复");
        }

        String cronExpression = normalizeAndValidateCron(request.cronExpression());
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime nextExpectedAt = CronExpression.parse(cronExpression).next(now);
        if (nextExpectedAt == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Cron 表达式无法计算下一次执行时间");
        }

        MonitoredJob monitoredJob = new MonitoredJob();
        monitoredJob.setApplicationId(applicationId);
        monitoredJob.setJobCode(jobCode);
        monitoredJob.setName(request.name().trim());
        monitoredJob.setCronExpression(cronExpression);
        monitoredJob.setMaxDurationSeconds(request.maxDurationSeconds());
        monitoredJob.setGraceSeconds(request.graceSeconds());
        monitoredJob.setMinExpectedCount(request.minExpectedCount());
        monitoredJob.setNextExpectedAt(nextExpectedAt);
        monitoredJob.setStatus(ENABLED);
        monitoredJob.setCreatedAt(now);
        monitoredJob.setUpdatedAt(now);

        int affectedRows = monitoredJobMapper.insert(monitoredJob);
        if (affectedRows != 1 || monitoredJob.getId() == null) {
            throw new IllegalStateException("创建监控任务失败");
        }

        return new MonitoredJobResponse(
                monitoredJob.getId(),
                monitoredJob.getApplicationId(),
                monitoredJob.getJobCode(),
                monitoredJob.getName(),
                monitoredJob.getCronExpression(),
                monitoredJob.getMaxDurationSeconds(),
                monitoredJob.getGraceSeconds(),
                monitoredJob.getMinExpectedCount(),
                monitoredJob.getStatus(),
                monitoredJob.getCreatedAt()
        );
    }

    private String normalizeAndValidateCron(String cron) {
        String normalized = cron.trim().replaceAll("\\s+", " ");
        try {
            CronExpression.parse(normalized);
            return normalized;
        } catch (IllegalArgumentException exception) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Cron 表达式不合法，请使用 Spring 六段 Cron");
        }
    }
}
