package com.pulseops.execution.service;

import com.pulseops.application.domain.MonitoredApplication;
import com.pulseops.application.mapper.ApplicationMapper;
import com.pulseops.application.service.IntegrationKeyService;
import com.pulseops.common.exception.ApiException;
import com.pulseops.execution.domain.JobExecution;
import com.pulseops.execution.dto.FailExecutionRequest;
import com.pulseops.execution.dto.FinishExecutionResponse;
import com.pulseops.execution.dto.StartExecutionRequest;
import com.pulseops.execution.dto.StartExecutionResponse;
import com.pulseops.execution.dto.SuccessExecutionRequest;
import com.pulseops.execution.mapper.JobExecutionMapper;
import com.pulseops.job.domain.MonitoredJob;
import com.pulseops.job.mapper.MonitoredJobMapper;
import com.pulseops.incident.service.IncidentService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class ExecutionReportService {

    private static final String BEARER_PREFIX = "Bearer ";
    private static final String ENABLED = "ENABLED";
    private static final String RUNNING = "RUNNING";
    private static final String SUCCESS = "SUCCESS";
    private static final String FAILED = "FAILED";
    private static final String ABNORMAL = "ABNORMAL";

    private final ApplicationMapper applicationMapper;
    private final IntegrationKeyService integrationKeyService;
    private final MonitoredJobMapper monitoredJobMapper;
    private final JobExecutionMapper jobExecutionMapper;
    private final IncidentService incidentService;

    public ExecutionReportService(ApplicationMapper applicationMapper,
                                  IntegrationKeyService integrationKeyService,
                                  MonitoredJobMapper monitoredJobMapper,
                                  JobExecutionMapper jobExecutionMapper,
                                  IncidentService incidentService) {
        this.applicationMapper = applicationMapper;
        this.integrationKeyService = integrationKeyService;
        this.monitoredJobMapper = monitoredJobMapper;
        this.jobExecutionMapper = jobExecutionMapper;
        this.incidentService = incidentService;
    }

    @Transactional
    public StartExecutionResponse start(String authorization, StartExecutionRequest request) {
        MonitoredApplication application = authenticate(authorization);
        String jobCode = request.jobCode().trim();
        MonitoredJob job = monitoredJobMapper.selectByApplicationIdAndJobCode(application.getId(), jobCode);

        if (job == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "当前接入应用下不存在该任务");
        }
        if (!ENABLED.equals(job.getStatus())) {
            throw new ApiException(HttpStatus.CONFLICT, "任务当前未启用，不能开始上报");
        }

        LocalDateTime now = LocalDateTime.now();
        JobExecution execution = new JobExecution();
        execution.setExecutionId(UUID.randomUUID().toString());
        execution.setApplicationId(application.getId());
        execution.setJobId(job.getId());
        execution.setStatus(RUNNING);
        execution.setStartedAt(now);
        execution.setCreatedAt(now);
        execution.setUpdatedAt(now);

        int affectedRows = jobExecutionMapper.insert(execution);
        if (affectedRows != 1 || execution.getId() == null) {
            throw new IllegalStateException("创建任务执行记录失败");
        }

        return new StartExecutionResponse(
                execution.getExecutionId(),
                job.getJobCode(),
                execution.getStatus(),
                execution.getStartedAt()
        );
    }

    @Transactional
    public FinishExecutionResponse success(String authorization,
                                           String executionId,
                                           SuccessExecutionRequest request) {
        Long actualCount = request == null ? null : request.actualCount();
        return finish(authorization, executionId, SUCCESS, null, actualCount);
    }

    @Transactional
    public FinishExecutionResponse fail(String authorization,
                                        String executionId,
                                        FailExecutionRequest request) {
        return finish(authorization, executionId, FAILED, request.failureMessage().trim(), null);
    }

    private FinishExecutionResponse finish(String authorization,
                                            String executionId,
                                            String targetStatus,
                                            String failureMessage,
                                            Long actualCount) {
        MonitoredApplication application = authenticate(authorization);
        String normalizedExecutionId = executionId.trim();
        JobExecution execution = jobExecutionMapper.selectByApplicationIdAndExecutionId(
                application.getId(), normalizedExecutionId);

        if (execution == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "当前接入应用下不存在该执行记录");
        }
        if (!RUNNING.equals(execution.getStatus())) {
            throw new ApiException(HttpStatus.CONFLICT, "执行记录已结束，不能重复上报");
        }

        String finalStatus = targetStatus;
        String finalFailureMessage = failureMessage;
        if (SUCCESS.equals(targetStatus)) {
            MonitoredJob job = monitoredJobMapper.selectByApplicationIdAndId(
                    application.getId(), execution.getJobId());
            if (job == null) {
                throw new IllegalStateException("执行记录关联的监控任务不存在");
            }
            Long minExpectedCount = job.getMinExpectedCount();
            if (minExpectedCount != null && actualCount == null) {
                throw new ApiException(HttpStatus.BAD_REQUEST,
                        "该任务启用了最低处理数量断言，success 上报必须提供 actualCount");
            }
            if (minExpectedCount != null && actualCount < minExpectedCount) {
                finalStatus = ABNORMAL;
                finalFailureMessage = "实际处理数量 " + actualCount
                        + "，低于最低期望数量 " + minExpectedCount;
            }
        }

        LocalDateTime finishedAt = LocalDateTime.now();
        int affectedRows = jobExecutionMapper.finishIfRunning(
                application.getId(),
                normalizedExecutionId,
                finalStatus,
                finishedAt,
                finalFailureMessage,
                actualCount
        );
        if (affectedRows != 1) {
            throw new ApiException(HttpStatus.CONFLICT, "执行记录状态已变化，请勿重复上报");
        }

        if (FAILED.equals(targetStatus)) {
            incidentService.createMissingFailedIncident(execution.getId(), finishedAt);
        }
        if (ABNORMAL.equals(finalStatus)) {
            incidentService.createMissingAbnormalIncident(execution.getId(), finishedAt);
        }

        return new FinishExecutionResponse(
                normalizedExecutionId,
                finalStatus,
                finishedAt,
                finalFailureMessage,
                actualCount
        );
    }

    private MonitoredApplication authenticate(String authorization) {
        if (authorization == null || !authorization.startsWith(BEARER_PREFIX)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "缺少有效的 Bearer integrationKey");
        }

        String integrationKey = authorization.substring(BEARER_PREFIX.length()).trim();
        if (integrationKey.isEmpty()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "缺少有效的 Bearer integrationKey");
        }

        String integrationKeyHash = integrationKeyService.hash(integrationKey);
        MonitoredApplication application = applicationMapper.selectByIntegrationKeyHash(integrationKeyHash);
        if (application == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "integrationKey 不正确");
        }
        if (!ENABLED.equals(application.getStatus())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "接入应用已禁用");
        }
        return application;
    }
}
