package com.pulseops.demo.client;

import com.pulseops.demo.config.PulseOpsProperties;
import com.pulseops.demo.dto.FailExecutionRequest;
import com.pulseops.demo.dto.PulseOpsApiResponse;
import com.pulseops.demo.dto.StartExecutionRequest;
import com.pulseops.demo.dto.StartExecutionResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Optional;

@Component
public class PulseOpsClient {

    private static final Logger log = LoggerFactory.getLogger(PulseOpsClient.class);
    private static final String BEARER_PREFIX = "Bearer ";

    private final RestClient restClient;
    private final PulseOpsProperties properties;

    public PulseOpsClient(RestClient pulseOpsRestClient,
                          PulseOpsProperties properties) {
        this.restClient = pulseOpsRestClient;
        this.properties = properties;
    }

    public Optional<String> tryStart(String jobCode) {
        try {
            PulseOpsApiResponse<StartExecutionResponse> response = restClient.post()
                    .uri("/api/v1/ingest/executions/start")
                    .header(HttpHeaders.AUTHORIZATION, authorizationValue())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new StartExecutionRequest(jobCode))
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {
                    });

            if (response == null || response.code() != 0 || response.data() == null
                    || response.data().executionId() == null) {
                throw new IllegalStateException("PulseOps start 响应缺少有效 executionId");
            }

            String executionId = response.data().executionId();
            log.info("PulseOps start 上报成功，jobCode={}, executionId={}",
                    jobCode, executionId);
            return Optional.of(executionId);
        } catch (Exception exception) {
            log.warn("PulseOps start 上报失败，原业务任务继续执行，jobCode={}",
                    jobCode, exception);
            return Optional.empty();
        }
    }

    public void trySuccess(String executionId) {
        try {
            restClient.post()
                    .uri("/api/v1/ingest/executions/{executionId}/success", executionId)
                    .header(HttpHeaders.AUTHORIZATION, authorizationValue())
                    .retrieve()
                    .toBodilessEntity();
            log.info("PulseOps success 上报成功，executionId={}", executionId);
        } catch (Exception exception) {
            log.warn("PulseOps success 上报失败，不影响已完成的业务任务，executionId={}",
                    executionId, exception);
        }
    }

    public void tryFail(String executionId, String failureMessage) {
        try {
            restClient.post()
                    .uri("/api/v1/ingest/executions/{executionId}/fail", executionId)
                    .header(HttpHeaders.AUTHORIZATION, authorizationValue())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new FailExecutionRequest(failureMessage))
                    .retrieve()
                    .toBodilessEntity();
            log.info("PulseOps fail 上报成功，executionId={}", executionId);
        } catch (Exception exception) {
            log.warn("PulseOps fail 上报失败，不覆盖原业务异常，executionId={}",
                    executionId, exception);
        }
    }

    private String authorizationValue() {
        String integrationKey = properties.getIntegrationKey();
        if (integrationKey == null || integrationKey.isBlank()) {
            throw new IllegalStateException(
                    "未配置 PULSEOPS_INTEGRATION_KEY，无法向 PulseOps 上报");
        }
        return BEARER_PREFIX + integrationKey.trim();
    }
}
