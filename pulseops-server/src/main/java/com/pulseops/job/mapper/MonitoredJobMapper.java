package com.pulseops.job.mapper;

import com.pulseops.job.domain.MonitoredJob;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface MonitoredJobMapper {

    int insert(MonitoredJob monitoredJob);

    int countByApplicationIdAndJobCode(@Param("applicationId") Long applicationId,
                                       @Param("jobCode") String jobCode);

    MonitoredJob selectByApplicationIdAndJobCode(@Param("applicationId") Long applicationId,
                                                  @Param("jobCode") String jobCode);

    MonitoredJob selectByApplicationIdAndId(@Param("applicationId") Long applicationId,
                                             @Param("jobId") Long jobId);

    List<MonitoredJob> selectEnabledForMissedScan();

    int initializeNextExpectedAtIfMissing(@Param("jobId") Long jobId,
                                          @Param("nextExpectedAt") LocalDateTime nextExpectedAt,
                                          @Param("updatedAt") LocalDateTime updatedAt);

    int advanceNextExpectedAt(@Param("jobId") Long jobId,
                              @Param("expectedAt") LocalDateTime expectedAt,
                              @Param("nextExpectedAt") LocalDateTime nextExpectedAt,
                              @Param("updatedAt") LocalDateTime updatedAt);
}
