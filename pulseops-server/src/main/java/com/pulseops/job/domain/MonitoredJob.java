package com.pulseops.job.domain;

import java.time.LocalDateTime;

public class MonitoredJob {

    private Long id;
    private Long applicationId;
    private String jobCode;
    private String name;
    private String cronExpression;
    private Integer maxDurationSeconds;
    private Integer graceSeconds;
    private Long minExpectedCount;
    private LocalDateTime nextExpectedAt;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getApplicationId() {
        return applicationId;
    }

    public void setApplicationId(Long applicationId) {
        this.applicationId = applicationId;
    }

    public String getJobCode() {
        return jobCode;
    }

    public void setJobCode(String jobCode) {
        this.jobCode = jobCode;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCronExpression() {
        return cronExpression;
    }

    public void setCronExpression(String cronExpression) {
        this.cronExpression = cronExpression;
    }

    public Integer getMaxDurationSeconds() {
        return maxDurationSeconds;
    }

    public void setMaxDurationSeconds(Integer maxDurationSeconds) {
        this.maxDurationSeconds = maxDurationSeconds;
    }

    public Integer getGraceSeconds() {
        return graceSeconds;
    }

    public void setGraceSeconds(Integer graceSeconds) {
        this.graceSeconds = graceSeconds;
    }

    public Long getMinExpectedCount() {
        return minExpectedCount;
    }

    public void setMinExpectedCount(Long minExpectedCount) {
        this.minExpectedCount = minExpectedCount;
    }

    public LocalDateTime getNextExpectedAt() {
        return nextExpectedAt;
    }

    public void setNextExpectedAt(LocalDateTime nextExpectedAt) {
        this.nextExpectedAt = nextExpectedAt;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
