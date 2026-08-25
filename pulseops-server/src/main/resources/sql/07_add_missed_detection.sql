USE pulseops;

ALTER TABLE po_monitored_job
    ADD COLUMN next_expected_at DATETIME(3) NULL
        COMMENT '下一次应收到 start 上报的 Cron 预期时间' AFTER grace_seconds,
    ADD KEY idx_monitored_job_missed_scan (status, next_expected_at);

ALTER TABLE po_job_execution
    ADD COLUMN scheduled_at DATETIME(3) NULL
        COMMENT '该执行对应的 Cron 预期时间' AFTER status,
    MODIFY COLUMN started_at DATETIME(3) NULL
        COMMENT '实际收到 start 上报的时间，MISSED 时为空',
    ADD UNIQUE KEY uk_job_execution_job_scheduled (job_id, scheduled_at);
