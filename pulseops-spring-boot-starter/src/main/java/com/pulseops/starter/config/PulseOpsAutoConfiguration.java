package com.pulseops.starter.config;

import com.pulseops.starter.aop.PulseMonitoredJobAspect;
import com.pulseops.starter.client.PulseOpsReporterClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;

@AutoConfiguration
@EnableConfigurationProperties(PulseOpsStarterProperties.class)
@EnableAspectJAutoProxy(proxyTargetClass = true)
@ConditionalOnProperty(prefix = "pulseops", name = "enabled",
        havingValue = "true", matchIfMissing = true)
public class PulseOpsAutoConfiguration {

    @Bean("pulseOpsStarterRestClient")
    @ConditionalOnMissingBean(name = "pulseOpsStarterRestClient")
    public RestClient pulseOpsStarterRestClient(PulseOpsStarterProperties properties) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(properties.getConnectTimeoutMillis()))
                .build();
        JdkClientHttpRequestFactory requestFactory =
                new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(Duration.ofMillis(properties.getReadTimeoutMillis()));

        return RestClient.builder()
                .baseUrl(properties.getBaseUrl())
                .requestFactory(requestFactory)
                .build();
    }

    @Bean
    @ConditionalOnMissingBean
    public PulseOpsReporterClient pulseOpsReporterClient(
            @Qualifier("pulseOpsStarterRestClient") RestClient restClient,
            PulseOpsStarterProperties properties) {
        return new PulseOpsReporterClient(restClient, properties);
    }

    @Bean
    @ConditionalOnMissingBean
    public PulseMonitoredJobAspect pulseMonitoredJobAspect(
            PulseOpsReporterClient reporterClient) {
        return new PulseMonitoredJobAspect(reporterClient);
    }
}
