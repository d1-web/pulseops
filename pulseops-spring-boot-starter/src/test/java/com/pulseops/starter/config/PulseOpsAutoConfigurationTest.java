package com.pulseops.starter.config;

import com.pulseops.starter.aop.PulseMonitoredJobAspect;
import com.pulseops.starter.annotation.PulseMonitoredJob;
import com.pulseops.starter.client.PulseOpsReporterClient;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PulseOpsAutoConfigurationTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(PulseOpsAutoConfiguration.class));

    @Test
    void shouldCreateStarterBeansByDefault() {
        contextRunner
                .withPropertyValues(
                        "pulseops.base-url=http://localhost:8080",
                        "pulseops.integration-key=pls_test-key")
                .run(context -> {
                    assertThat(context).hasSingleBean(PulseOpsStarterProperties.class);
                    assertThat(context).hasSingleBean(PulseOpsReporterClient.class);
                    assertThat(context).hasSingleBean(PulseMonitoredJobAspect.class);
                });
    }

    @Test
    void shouldAllowStarterToBeDisabled() {
        contextRunner
                .withPropertyValues("pulseops.enabled=false")
                .run(context -> {
                    assertThat(context).doesNotHaveBean(PulseOpsReporterClient.class);
                    assertThat(context).doesNotHaveBean(PulseMonitoredJobAspect.class);
                });
    }

    @Test
    void shouldProxyAnnotatedBusinessMethod() {
        contextRunner
                .withUserConfiguration(TestBusinessConfiguration.class)
                .withPropertyValues("pulseops.integration-key=pls_test-key")
                .run(context -> {
                    PulseOpsReporterClient client = context.getBean(PulseOpsReporterClient.class);
                    when(client.tryStart("daily-report"))
                            .thenReturn(Optional.of("execution-1"));

                    String result = context.getBean(TestBusinessJob.class).runJob();

                    assertThat(result).isEqualTo("done");
                    verify(client).tryStart("daily-report");
                    verify(client).trySuccess("execution-1");
                });
    }

    @Configuration(proxyBeanMethods = false)
    static class TestBusinessConfiguration {

        @Bean
        PulseOpsReporterClient pulseOpsReporterClient() {
            return mock(PulseOpsReporterClient.class);
        }

        @Bean
        TestBusinessJob testBusinessJob() {
            return new TestBusinessJob();
        }
    }

    static class TestBusinessJob {

        @PulseMonitoredJob(code = "daily-report")
        public String runJob() {
            return "done";
        }
    }
}
