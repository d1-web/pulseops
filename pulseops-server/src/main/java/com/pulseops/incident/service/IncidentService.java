package com.pulseops.incident.service;

import com.pulseops.incident.mapper.IncidentMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Objects;

@Service
public class IncidentService {

    private final IncidentMapper incidentMapper;

    public IncidentService(IncidentMapper incidentMapper) {
        this.incidentMapper = incidentMapper;
    }

    @Transactional
    public int createMissingTimeoutIncidents(LocalDateTime createdAt) {
        Objects.requireNonNull(createdAt, "事故创建时间不能为空");
        return incidentMapper.insertMissingTimeoutIncidents(createdAt);
    }

    @Transactional
    public int createMissingMissedIncident(Long jobId,
                                           LocalDateTime scheduledAt,
                                           LocalDateTime createdAt) {
        Objects.requireNonNull(jobId, "监控任务 ID 不能为空");
        Objects.requireNonNull(scheduledAt, "预期执行时间不能为空");
        Objects.requireNonNull(createdAt, "事故创建时间不能为空");
        return incidentMapper.insertMissingMissedIncident(jobId, scheduledAt, createdAt);
    }

    @Transactional
    public int createMissingFailedIncident(Long jobExecutionId, LocalDateTime createdAt) {
        Objects.requireNonNull(jobExecutionId, "任务执行记录 ID 不能为空");
        Objects.requireNonNull(createdAt, "事故创建时间不能为空");
        return incidentMapper.insertMissingFailedIncident(jobExecutionId, createdAt);
    }

    @Transactional
    public int createMissingAbnormalIncident(Long jobExecutionId, LocalDateTime createdAt) {
        Objects.requireNonNull(jobExecutionId, "任务执行记录 ID 不能为空");
        Objects.requireNonNull(createdAt, "事故创建时间不能为空");
        return incidentMapper.insertMissingAbnormalIncident(jobExecutionId, createdAt);
    }
}
