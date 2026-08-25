package com.pulseops.demo.config;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "pulseops")
public class PulseOpsProperties {

    @NotBlank(message = "pulseops.base-url 不能为空")
    private String baseUrl = "http://localhost:8080";

    private String integrationKey;

    @Min(value = 100, message = "连接超时不能小于 100ms")
    @Max(value = 10000, message = "连接超时不能超过 10000ms")
    private int connectTimeoutMillis = 1000;

    @Min(value = 100, message = "读取超时不能小于 100ms")
    @Max(value = 10000, message = "读取超时不能超过 10000ms")
    private int readTimeoutMillis = 2000;

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public String getIntegrationKey() {
        return integrationKey;
    }

    public void setIntegrationKey(String integrationKey) {
        this.integrationKey = integrationKey;
    }

    public int getConnectTimeoutMillis() {
        return connectTimeoutMillis;
    }

    public void setConnectTimeoutMillis(int connectTimeoutMillis) {
        this.connectTimeoutMillis = connectTimeoutMillis;
    }

    public int getReadTimeoutMillis() {
        return readTimeoutMillis;
    }

    public void setReadTimeoutMillis(int readTimeoutMillis) {
        this.readTimeoutMillis = readTimeoutMillis;
    }
}
