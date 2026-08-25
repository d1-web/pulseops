package com.pulseops.starter.client;

import com.pulseops.starter.config.PulseOpsStarterProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

import java.util.Optional;

public class PulseOpsReporterClient {

    private static final Logger log = LoggerFactory.getLogger(PulseOpsReporterClient.class);
    private static final String BEARER_PREFIX = "Bearer ";

    private final RestClient restClient;
    private final PulseOpsStarterProperties properties;

    public PulseOpsReporterClient(RestClient restClient,
                                  PulseOpsStarterProperties properties) {
        this.restClient = restClient;
        this.properties = properties;
    }

    public Optional<String> tryStart(String jobCode) {
        try {
            ApiResponse<StartResponse> response = restClient.post()
                    .uri("/api/v1/ingest/executions/start")
                    .header(HttpHeaders.AUTHORIZATION, authorizationValue())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new StartRequest(jobCode))
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {
                    });

            if (response == null || response.code() != 0 || response.data() == null
                    || response.data().executionId() == null
                    || response.data().executionId().isBlank()) {
                throw new IllegalStateException("PulseOps start 响应缺少有效 executionId");
            }
            return Optional.of(response.data().executionId());
        } catch (Exception exception) {
            log.warn("PulseOps start 上报失败，业务方法继续执行，jobCode={}",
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
        } catch (Exception exception) {
            log.warn("PulseOps success 上报失败，不影响已完成的业务方法，executionId={}",
                    executionId, exception);
        }
    }

    public void tryFail(String executionId, String failureMessage) {
        try {
            restClient.post()
                    .uri("/api/v1/ingest/executions/{executionId}/fail", executionId)
                    .header(HttpHeaders.AUTHORIZATION, authorizationValue())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new FailRequest(failureMessage))
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception exception) {
            log.warn("PulseOps fail 上报失败，不覆盖原业务异常，executionId={}",
                    executionId, exception);
        }
    }

    private String authorizationValue() {
        String integrationKey = properties.getIntegrationKey();
        if (integrationKey == null || integrationKey.isBlank()) {
            throw new IllegalStateException("未配置 pulseops.integration-key");
        }
        return BEARER_PREFIX + integrationKey.trim();
    }

    private record StartRequest(String jobCode) {
    }

    private record FailRequest(String failureMessage) {
    }

    private record ApiResponse<T>(int code, String message, T data) {
    }

    private record StartResponse(String executionId) {
    }
}
