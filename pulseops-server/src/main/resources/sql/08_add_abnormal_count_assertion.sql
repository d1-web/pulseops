USE pulseops;

ALTER TABLE po_monitored_job
    ADD COLUMN min_expected_count BIGINT UNSIGNED NULL
        COMMENT '业务成功时允许的最低处理数量，为空表示不启用数量断言' AFTER grace_seconds;

ALTER TABLE po_job_execution
    ADD COLUMN actual_count BIGINT UNSIGNED NULL
        COMMENT '业务上报的实际处理数量' AFTER failure_message;
