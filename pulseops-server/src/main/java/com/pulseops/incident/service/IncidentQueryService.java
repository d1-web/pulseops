package com.pulseops.incident.service;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.pulseops.application.mapper.ApplicationMapper;
import com.pulseops.common.exception.ApiException;
import com.pulseops.incident.domain.Incident;
import com.pulseops.incident.dto.IncidentListItemResponse;
import com.pulseops.incident.dto.IncidentPageResponse;
import com.pulseops.incident.mapper.IncidentMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class IncidentQueryService {

    private static final int MAX_PAGE_SIZE = 100;

    private final ApplicationMapper applicationMapper;
    private final IncidentMapper incidentMapper;

    public IncidentQueryService(ApplicationMapper applicationMapper,
                                IncidentMapper incidentMapper) {
        this.applicationMapper = applicationMapper;
        this.incidentMapper = incidentMapper;
    }

    @Transactional(readOnly = true)
    public IncidentPageResponse listByApplication(Long applicationId,
                                                  int pageNum,
                                                  int pageSize) {
        validatePage(pageNum, pageSize);

        if (applicationMapper.selectById(applicationId) == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "接入应用不存在");
        }

        PageHelper.startPage(pageNum, pageSize);
        PageInfo<Incident> pageInfo;
        try {
            List<Incident> incidents = incidentMapper.selectByApplicationId(applicationId);
            pageInfo = new PageInfo<>(incidents);
        } finally {
            PageHelper.clearPage();
        }

        List<IncidentListItemResponse> items = pageInfo.getList().stream()
                .map(this::toListItem)
                .toList();

        return new IncidentPageResponse(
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

    private IncidentListItemResponse toListItem(Incident incident) {
        return new IncidentListItemResponse(
                incident.getId(),
                incident.getJobId(),
                incident.getExecutionId(),
                incident.getIncidentType(),
                incident.getStatus(),
                incident.getTitle(),
                incident.getSummary(),
                incident.getDetectedAt(),
                incident.getCreatedAt()
        );
    }
}
