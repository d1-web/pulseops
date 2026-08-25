USE pulseops;

CREATE TABLE IF NOT EXISTS po_job_execution (
    id             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '执行记录主键',
    execution_id   CHAR(36)        NOT NULL COMMENT '对外暴露的执行 ID',
    application_id BIGINT UNSIGNED NOT NULL COMMENT '所属接入应用',
    job_id         BIGINT UNSIGNED NOT NULL COMMENT '所属监控任务',
    status         VARCHAR(20)     NOT NULL COMMENT 'WAITING/RUNNING/SUCCESS/FAILED/TIMEOUT/MISSED/ABNORMAL',
    started_at     DATETIME(3)     NOT NULL COMMENT '收到 start 上报的时间',
    finished_at    DATETIME(3)     NULL COMMENT '收到 success/fail 或系统判定结束的时间',
    failure_message VARCHAR(1000)  NULL COMMENT '失败信息',
    created_at     DATETIME(3)     NOT NULL COMMENT '创建时间',
    updated_at     DATETIME(3)     NOT NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_job_execution_execution_id (execution_id),
    KEY idx_job_execution_job_started (job_id, started_at),
    KEY idx_job_execution_status_started (status, started_at),
    CONSTRAINT fk_job_execution_application
        FOREIGN KEY (application_id) REFERENCES po_application(id),
    CONSTRAINT fk_job_execution_job
        FOREIGN KEY (job_id) REFERENCES po_monitored_job(id),
    CONSTRAINT ck_job_execution_status
        CHECK (status IN ('WAITING', 'RUNNING', 'SUCCESS', 'FAILED', 'TIMEOUT', 'MISSED', 'ABNORMAL'))
) ENGINE=InnoDB COMMENT='PulseOps 任务执行记录';
