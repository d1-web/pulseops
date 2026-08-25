USE pulseops;

CREATE TABLE IF NOT EXISTS po_monitored_job (
    id                   BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '监控任务主键',
    application_id       BIGINT UNSIGNED NOT NULL COMMENT '所属接入应用',
    job_code             VARCHAR(100)    NOT NULL COMMENT '应用范围内唯一的任务编码',
    name                 VARCHAR(100)    NOT NULL COMMENT '任务名称',
    cron_expression      VARCHAR(100)    NOT NULL COMMENT 'Spring 六段 Cron，仅用于计算预期执行时间',
    max_duration_seconds INT UNSIGNED    NOT NULL COMMENT '允许的最大执行时长（秒）',
    grace_seconds        INT UNSIGNED    NOT NULL DEFAULT 0 COMMENT '允许延迟开始的宽限时间（秒）',
    status               VARCHAR(20)     NOT NULL DEFAULT 'ENABLED' COMMENT 'ENABLED/DISABLED/PAUSED',
    created_at           DATETIME(3)     NOT NULL COMMENT '创建时间',
    updated_at           DATETIME(3)     NOT NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_monitored_job_application_code (application_id, job_code),
    KEY idx_monitored_job_status (status),
    CONSTRAINT fk_monitored_job_application
        FOREIGN KEY (application_id) REFERENCES po_application(id),
    CONSTRAINT ck_monitored_job_status
        CHECK (status IN ('ENABLED', 'DISABLED', 'PAUSED'))
) ENGINE=InnoDB COMMENT='PulseOps 监控任务';
