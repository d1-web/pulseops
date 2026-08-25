package com.pulseops.demo.service;

import com.pulseops.demo.client.PulseOpsClient;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class MonitoredJobRunner {

    private static final int MAX_FAILURE_MESSAGE_LENGTH = 1000;

    private final PulseOpsClient pulseOpsClient;

    public MonitoredJobRunner(PulseOpsClient pulseOpsClient) {
        this.pulseOpsClient = pulseOpsClient;
    }

    public void run(String jobCode, Runnable businessTask) {
        Optional<String> executionId = pulseOpsClient.tryStart(jobCode);

        try {
            businessTask.run();
            executionId.ifPresent(pulseOpsClient::trySuccess);
        } catch (RuntimeException exception) {
            executionId.ifPresent(id ->
                    pulseOpsClient.tryFail(id, normalizeFailureMessage(exception)));
            throw exception;
        }
    }

    private String normalizeFailureMessage(RuntimeException exception) {
        String message = exception.getMessage();
        if (message == null || message.isBlank()) {
            message = exception.getClass().getSimpleName();
        } else {
            message = message.trim();
        }
        return message.length() <= MAX_FAILURE_MESSAGE_LENGTH
                ? message
                : message.substring(0, MAX_FAILURE_MESSAGE_LENGTH);
    }
}
