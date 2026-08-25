package com.pulseops.incident.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;

@Mapper
public interface IncidentOperationLogMapper {

    void insert(@Param("applicationId") Long applicationId,
                @Param("incidentId") Long incidentId,
                @Param("action") String action,
                @Param("previousStatus") String previousStatus,
                @Param("newStatus") String newStatus,
                @Param("detail") String detail,
                @Param("operatedAt") LocalDateTime operatedAt);
}
