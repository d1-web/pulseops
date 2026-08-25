package com.pulseops.incident.service;

import com.pulseops.application.mapper.ApplicationMapper;
import com.pulseops.common.exception.ApiException;
import com.pulseops.execution.domain.JobExecution;
import com.pulseops.execution.mapper.JobExecutionMapper;
import com.pulseops.incident.domain.Incident;
import com.pulseops.incident.dto.CloseIncidentRequest;
import com.pulseops.incident.dto.IncidentCloseResponse;
import com.pulseops.incident.dto.IncidentRecoveryResponse;
import com.pulseops.incident.dto.IncidentStatusResponse;
import com.pulseops.incident.dto.RecoverIncidentRequest;
import com.pulseops.incident.mapper.IncidentMapper;
import com.pulseops.incident.mapper.IncidentOperationLogMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class IncidentStatusService {

    private static final String OPEN = "OPEN";
    private static final String ACKNOWLEDGED = "ACKNOWLEDGED";
    private static final String PROCESSING = "PROCESSING";
    private static final String RECOVERED = "RECOVERED";
    private static final String CLOSED = "CLOSED";
    private static final String SUCCESS = "SUCCESS";

    private final ApplicationMapper applicationMapper;
    private final IncidentMapper incidentMapper;
    private final JobExecutionMapper jobExecutionMapper;
    private final IncidentOperationLogMapper incidentOperationLogMapper;

    public IncidentStatusService(ApplicationMapper applicationMapper,
                                 IncidentMapper incidentMapper,
                                 JobExecutionMapper jobExecutionMapper,
                                 IncidentOperationLogMapper incidentOperationLogMapper) {
        this.applicationMapper = applicationMapper;
        this.incidentMapper = incidentMapper;
        this.jobExecutionMapper = jobExecutionMapper;
        this.incidentOperationLogMapper = incidentOperationLogMapper;
    }

    @Transactional
    public IncidentStatusResponse startProcessing(Long applicationId, Long incidentId) {
        if (applicationMapper.selectById(applicationId) == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "接入应用不存在");
        }

        Incident incident = incidentMapper.selectByApplicationIdAndId(applicationId, incidentId);
        if (incident == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "当前应用下不存在该事故");
        }
        String previousStatus = incident.getStatus();
        if (!OPEN.equals(previousStatus) && !ACKNOWLEDGED.equals(previousStatus)) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "只有 OPEN 或 ACKNOWLEDGED 状态的事故可以开始处理，当前状态为 "
                            + previousStatus);
        }

        LocalDateTime updatedAt = LocalDateTime.now();
        int affectedRows = incidentMapper.startProcessingIfAllowed(
                applicationId, incidentId, updatedAt);
        if (affectedRows != 1) {
            throw new ApiException(HttpStatus.CONFLICT, "事故状态已变化，请刷新后重试");
        }

        incidentOperationLogMapper.insert(
                applicationId,
                incidentId,
                "START_PROCESSING",
                previousStatus,
                PROCESSING,
                null,
                updatedAt);

        return new IncidentStatusResponse(
                incidentId,
                previousStatus,
                PROCESSING,
                updatedAt
        );
    }

    @Transactional
    public IncidentRecoveryResponse recover(Long applicationId,
                                            Long incidentId,
                                            RecoverIncidentRequest request) {
        if (applicationMapper.selectById(applicationId) == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "接入应用不存在");
        }

        Incident incident = incidentMapper.selectByApplicationIdAndId(applicationId, incidentId);
        if (incident == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "当前应用下不存在该事故");
        }
        if (!PROCESSING.equals(incident.getStatus())) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "只有 PROCESSING 状态的事故可以恢复，当前状态为 " + incident.getStatus());
        }

        String verificationExecutionId = request.verificationExecutionId().trim();
        JobExecution verificationExecution =
                jobExecutionMapper.selectByApplicationIdAndExecutionId(
                        applicationId, verificationExecutionId);
        if (verificationExecution == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "当前应用下不存在该验证执行记录");
        }
        if (!incident.getJobId().equals(verificationExecution.getJobId())) {
            throw new ApiException(HttpStatus.CONFLICT, "验证执行记录不属于该事故的监控任务");
        }
        if (!SUCCESS.equals(verificationExecution.getStatus())) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "验证执行记录必须为 SUCCESS，当前状态为 "
                            + verificationExecution.getStatus());
        }
        if (verificationExecution.getStartedAt() == null
                || incident.getDetectedAt() == null
                || !verificationExecution.getStartedAt().isAfter(incident.getDetectedAt())) {
            throw new ApiException(HttpStatus.CONFLICT, "验证执行记录必须在事故发生后启动");
        }

        LocalDateTime recoveredAt = LocalDateTime.now();
        int affectedRows = incidentMapper.recoverIfProcessing(
                applicationId,
                incidentId,
                verificationExecution.getId(),
                recoveredAt);
        if (affectedRows != 1) {
            throw new ApiException(HttpStatus.CONFLICT, "事故状态已变化，请刷新后重试");
        }

        incidentOperationLogMapper.insert(
                applicationId,
                incidentId,
                "RECOVER",
                PROCESSING,
                RECOVERED,
                "verificationExecutionId=" + verificationExecutionId,
                recoveredAt);

        return new IncidentRecoveryResponse(
                incidentId,
                PROCESSING,
                RECOVERED,
                verificationExecutionId,
                recoveredAt
        );
    }


    @Transactional
    public IncidentCloseResponse close(Long applicationId,
                                       Long incidentId,
                                       CloseIncidentRequest request) {
        if (applicationMapper.selectById(applicationId) == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "接入应用不存在");
        }

        Incident incident = incidentMapper.selectByApplicationIdAndId(applicationId, incidentId);
        if (incident == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "当前应用下不存在该事故");
        }
        if (!RECOVERED.equals(incident.getStatus())) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "只有 RECOVERED 状态的事故可以关闭，当前状态为 " + incident.getStatus());
        }

        String closeNote = request.closeNote().trim();
        LocalDateTime closedAt = LocalDateTime.now();
        int affectedRows = incidentMapper.closeIfRecovered(
                applicationId,
                incidentId,
                closeNote,
                closedAt);
        if (affectedRows != 1) {
            throw new ApiException(HttpStatus.CONFLICT, "事故状态已变化，请刷新后重试");
        }

        incidentOperationLogMapper.insert(
                applicationId,
                incidentId,
                "CLOSE",
                RECOVERED,
                CLOSED,
                closeNote,
                closedAt);

        return new IncidentCloseResponse(
                incidentId,
                RECOVERED,
                CLOSED,
                closeNote,
                closedAt
        );
    }
}
