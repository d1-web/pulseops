package com.pulseops.execution.service;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.pulseops.application.mapper.ApplicationMapper;
import com.pulseops.common.exception.ApiException;
import com.pulseops.execution.domain.JobExecution;
import com.pulseops.execution.dto.ExecutionListItemResponse;
import com.pulseops.execution.dto.ExecutionPageResponse;
import com.pulseops.execution.mapper.JobExecutionMapper;
import com.pulseops.job.mapper.MonitoredJobMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class ExecutionQueryService {

    private static final int MAX_PAGE_SIZE = 100;

    private final ApplicationMapper applicationMapper;
    private final MonitoredJobMapper monitoredJobMapper;
    private final JobExecutionMapper jobExecutionMapper;

    public ExecutionQueryService(ApplicationMapper applicationMapper,
                                 MonitoredJobMapper monitoredJobMapper,
                                 JobExecutionMapper jobExecutionMapper) {
        this.applicationMapper = applicationMapper;
        this.monitoredJobMapper = monitoredJobMapper;
        this.jobExecutionMapper = jobExecutionMapper;
    }

    @Transactional(readOnly = true)
    public ExecutionPageResponse listByJob(Long applicationId,
                                           Long jobId,
                                           int pageNum,
                                           int pageSize) {
        validatePage(pageNum, pageSize);

        if (applicationMapper.selectById(applicationId) == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "接入应用不存在");
        }
        if (monitoredJobMapper.selectByApplicationIdAndId(applicationId, jobId) == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "当前应用下不存在该监控任务");
        }

        PageHelper.startPage(pageNum, pageSize);
        PageInfo<JobExecution> pageInfo;
        try {
            List<JobExecution> executions = jobExecutionMapper
                    .selectByApplicationIdAndJobId(applicationId, jobId);
            pageInfo = new PageInfo<>(executions);
        } finally {
            PageHelper.clearPage();
        }

        List<ExecutionListItemResponse> items = pageInfo.getList().stream()
                .map(this::toListItem)
                .toList();

        return new ExecutionPageResponse(
                items,
                pageInfo.getTotal(),
                pageInfo.getPageNum(),
                pageInfo.getPageSize(),
                pageInfo.getPages()
        );
    }

    private void validatePage(int pageNum, int pageSize) {
        if (pageNum < 1) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "pageNum 必须大于等于 1");
        }
        if (pageSize < 1 || pageSize > MAX_PAGE_SIZE) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "pageSize 必须在 1 到 100 之间");
        }
    }

    private ExecutionListItemResponse toListItem(JobExecution execution) {
        Long durationMs = execution.getStartedAt() == null || execution.getFinishedAt() == null
                ? null
                : ChronoUnit.MILLIS.between(execution.getStartedAt(), execution.getFinishedAt());
        return new ExecutionListItemResponse(
                execution.getExecutionId(),
                execution.getStatus(),
                execution.getScheduledAt(),
                execution.getStartedAt(),
                execution.getFinishedAt(),
                durationMs,
                execution.getFailureMessage(),
                execution.getActualCount()
        );
    }
}
