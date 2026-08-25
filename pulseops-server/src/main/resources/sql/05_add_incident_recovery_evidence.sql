USE pulseops;

ALTER TABLE po_incident
    ADD COLUMN recovery_execution_id BIGINT UNSIGNED NULL
        COMMENT '证明恢复成功的执行记录主键' AFTER detected_at,
    ADD COLUMN recovered_at DATETIME(3) NULL
        COMMENT '恢复验证通过时间' AFTER recovery_execution_id,
    ADD KEY idx_incident_recovery_execution (recovery_execution_id),
    ADD CONSTRAINT fk_incident_recovery_execution
        FOREIGN KEY (recovery_execution_id) REFERENCES po_job_execution(id);
