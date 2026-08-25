package com.pulseops.application.service;

import com.pulseops.application.domain.MonitoredApplication;
import com.pulseops.application.dto.ApplicationResponse;
import com.pulseops.application.dto.CreateApplicationRequest;
import com.pulseops.application.mapper.ApplicationMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class ApplicationService {

    private static final String ENABLED = "ENABLED";

    private final ApplicationMapper applicationMapper;
    private final IntegrationKeyService integrationKeyService;

    public ApplicationService(ApplicationMapper applicationMapper,
                              IntegrationKeyService integrationKeyService) {
        this.applicationMapper = applicationMapper;
        this.integrationKeyService = integrationKeyService;
    }

    @Transactional
    public ApplicationResponse create(CreateApplicationRequest request) {
        String integrationKey = integrationKeyService.generate();
        LocalDateTime now = LocalDateTime.now();

        MonitoredApplication application = new MonitoredApplication();
        application.setName(request.name().trim());
        application.setDescription(normalizeDescription(request.description()));
        application.setIntegrationKeyHash(integrationKeyService.hash(integrationKey));
        application.setKeyPrefix(integrationKey.substring(0, 12));
        application.setStatus(ENABLED);
        application.setCreatedAt(now);
        application.setUpdatedAt(now);

        int affectedRows = applicationMapper.insert(application);
        if (affectedRows != 1 || application.getId() == null) {
            throw new IllegalStateException("创建接入应用失败");
        }

        return new ApplicationResponse(
                application.getId(),
                application.getName(),
                application.getDescription(),
                application.getStatus(),
                integrationKey,
                application.getKeyPrefix(),
                application.getCreatedAt()
        );
    }

    private String normalizeDescription(String description) {
        if (description == null || description.isBlank()) {
            return null;
        }
        return description.trim();
    }
}
