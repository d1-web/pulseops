package com.pulseops.demo.client;

import com.pulseops.demo.config.PulseOpsProperties;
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

class PulseOpsClientTest {

    private MockRestServiceServer server;
    private PulseOpsClient pulseOpsClient;

    @BeforeEach
    void setUp() {
        PulseOpsProperties properties = new PulseOpsProperties();
        properties.setIntegrationKey("pls_test-key");

        RestClient.Builder builder = RestClient.builder()
                .baseUrl("http://localhost:8080");
        server = MockRestServiceServer.bindTo(builder).build();
        pulseOpsClient = new PulseOpsClient(builder.build(), properties);
    }

    @Test
    void shouldSendStartAndReadExecutionId() {
        server.expect(requestTo("http://localhost:8080/api/v1/ingest/executions/start"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer pls_test-key"))
                .andExpect(content().json("""
                        {"jobCode":"success-demo-job"}
                        """))
                .andRespond(withSuccess("""
                        {
                          "code": 0,
                          "message": "success",
                          "data": {
                            "executionId": "execution-1",
                            "jobCode": "success-demo-job",
                            "status": "RUNNING",
                            "startedAt": "2026-08-22T10:00:00"
                          }
                        }
                        """, MediaType.APPLICATION_JSON));

        Optional<String> executionId = pulseOpsClient.tryStart("success-demo-job");

        assertThat(executionId).contains("execution-1");
        server.verify();
    }

    @Test
    void shouldReturnEmptyWhenStartRequestFails() {
        server.expect(requestTo("http://localhost:8080/api/v1/ingest/executions/start"))
                .andRespond(withServerError());

        Optional<String> executionId = pulseOpsClient.tryStart("success-demo-job");

        assertThat(executionId).isEmpty();
        server.verify();
    }

    @Test
    void shouldSendSuccessWithExecutionId() {
        server.expect(requestTo(
                        "http://localhost:8080/api/v1/ingest/executions/execution-1/success"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer pls_test-key"))
                .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));

        pulseOpsClient.trySuccess("execution-1");

        server.verify();
    }

    @Test
    void shouldSendFailureMessage() {
        server.expect(requestTo(
                        "http://localhost:8080/api/v1/ingest/executions/execution-2/fail"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer pls_test-key"))
                .andExpect(content().json("""
                        {"failureMessage":"模拟数据库连接超时"}
                        """))
                .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));

        pulseOpsClient.tryFail("execution-2", "模拟数据库连接超时");

        server.verify();
    }
}
