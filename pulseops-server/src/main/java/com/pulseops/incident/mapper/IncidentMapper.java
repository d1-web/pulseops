package com.pulseops.incident.mapper;

import com.pulseops.incident.domain.Incident;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface IncidentMapper {

    int insertMissingTimeoutIncidents(@Param("createdAt") LocalDateTime createdAt);

    int insertMissingMissedIncident(@Param("jobId") Long jobId,
                                    @Param("scheduledAt") LocalDateTime scheduledAt,
                                    @Param("createdAt") LocalDateTime createdAt);

    int insertMissingFailedIncident(@Param("jobExecutionId") Long jobExecutionId,
                                    @Param("createdAt") LocalDateTime createdAt);

    int insertMissingAbnormalIncident(@Param("jobExecutionId") Long jobExecutionId,
                                      @Param("createdAt") LocalDateTime createdAt);

    List<Incident> selectByApplicationId(@Param("applicationId") Long applicationId);

    Incident selectByApplicationIdAndId(@Param("applicationId") Long applicationId,
                                        @Param("incidentId") Long incidentId);

    int startProcessingIfAllowed(@Param("applicationId") Long applicationId,
                                 @Param("incidentId") Long incidentId,
                                 @Param("updatedAt") LocalDateTime updatedAt);

    int recoverIfProcessing(@Param("applicationId") Long applicationId,
                            @Param("incidentId") Long incidentId,
                            @Param("recoveryExecutionId") Long recoveryExecutionId,
                            @Param("recoveredAt") LocalDateTime recoveredAt);

    int closeIfRecovered(@Param("applicationId") Long applicationId,
                         @Param("incidentId") Long incidentId,
                         @Param("closeNote") String closeNote,
                         @Param("closedAt") LocalDateTime closedAt);
}
