package com.pulseops.execution.mapper;

import com.pulseops.execution.domain.JobExecution;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface JobExecutionMapper {

    int insert(JobExecution execution);

    JobExecution selectByApplicationIdAndExecutionId(@Param("applicationId") Long applicationId,
                                                      @Param("executionId") String executionId);

    int finishIfRunning(@Param("applicationId") Long applicationId,
                        @Param("executionId") String executionId,
                        @Param("status") String status,
                        @Param("finishedAt") LocalDateTime finishedAt,
                        @Param("failureMessage") String failureMessage,
                        @Param("actualCount") Long actualCount);

    int markTimedOutExecutions(@Param("detectedAt") LocalDateTime detectedAt);

    int insertMissedExecutionIfNoStart(
            @Param("executionId") String executionId,
            @Param("applicationId") Long applicationId,
            @Param("jobId") Long jobId,
            @Param("scheduledAt") LocalDateTime scheduledAt,
            @Param("nextExpectedAt") LocalDateTime nextExpectedAt,
            @Param("deadlineAt") LocalDateTime deadlineAt,
            @Param("detectedAt") LocalDateTime detectedAt,
            @Param("failureMessage") String failureMessage);

    List<JobExecution> selectByApplicationIdAndJobId(
            @Param("applicationId") Long applicationId,
            @Param("jobId") Long jobId);
}
