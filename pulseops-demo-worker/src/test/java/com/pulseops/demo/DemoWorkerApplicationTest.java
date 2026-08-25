package com.pulseops.demo;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "demo.jobs.enabled=false")
class DemoWorkerApplicationTest {

    @Test
    void contextLoadsWithDemoJobsDisabled() {
    }
}
