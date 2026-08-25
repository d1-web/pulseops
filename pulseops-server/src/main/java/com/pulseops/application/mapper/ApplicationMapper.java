package com.pulseops.application.mapper;

import com.pulseops.application.domain.MonitoredApplication;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ApplicationMapper {

    int insert(MonitoredApplication application);

    MonitoredApplication selectById(Long id);

    MonitoredApplication selectByIntegrationKeyHash(String integrationKeyHash);
}
