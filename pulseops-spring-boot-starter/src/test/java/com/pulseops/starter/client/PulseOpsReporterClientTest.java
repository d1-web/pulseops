package com.pulseops.starter.client;

import com.pulseops.starter.config.PulseOpsStarterProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class PulseOpsReporterClientTest {

    private MockRestServiceServer server;
    private PulseOpsReporterClient client;

    @BeforeEach
    void setUp() {
        PulseOpsStarterProperties properties = new PulseOpsStarterProperties();
        properties.setIntegrationKey("pls_test-key");
        RestClient.Builder builder = RestClient.builder()
                .baseUrl("http://localhost:8080");
        server = MockRestServiceServer.bindTo(builder).build();
        client = new PulseOpsReporterClient(builder.build(), properties);
    }

    @Test
    void shouldSendStartAndReadExecutionId() {
        server.expect(requestTo("http://localhost:8080/api/v1/ingest/executions/start"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer pls_test-key"))
                .andExpect(content().json("""
                        {"jobCode":"daily-report"}
                        """))
                .andRespond(withSuccess("""
                        {
                          "code": 0,
                          "message": "success",
                          "data": {"executionId": "execution-1"}
                        }
                        """, MediaType.APPLICATION_JSON));

        Optional<String> executionId = client.tryStart("daily-report");

        assertThat(executionId).contains("execution-1");
        server.verify();
    }

    @Test
    void shouldSendSuccess() {
        server.expect(requestTo(
                        "http://localhost:8080/api/v1/ingest/executions/execution-1/success"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer pls_test-key"))
                .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));

        client.trySuccess("execution-1");

        server.verify();
    }

    @Test
    void shouldSendFailureMessage() {
        server.expect(requestTo(
                        "http://localhost:8080/api/v1/ingest/executions/execution-2/fail"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer pls_test-key"))
                .andExpect(content().json("""
                        {"failureMessage":"数据库连接失败"}
                        """))
                .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));

        client.tryFail("execution-2", "数据库连接失败");

        server.verify();
    }

    @Test
    void shouldFailOpenWhenPulseOpsIsUnavailable() {
        server.expect(requestTo("http://localhost:8080/api/v1/ingest/executions/start"))
                .andRespond(withServerError());

        Optional<String> executionId = client.tryStart("daily-report");

        assertThat(executionId).isEmpty();
        server.verify();
    }
}
