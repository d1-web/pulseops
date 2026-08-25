USE pulseops;

CREATE TABLE IF NOT EXISTS po_incident (
    id               BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '事故主键',
    application_id   BIGINT UNSIGNED NOT NULL COMMENT '所属接入应用',
    job_id           BIGINT UNSIGNED NOT NULL COMMENT '所属监控任务',
    job_execution_id BIGINT UNSIGNED NOT NULL COMMENT '触发事故的执行记录主键',
    incident_type    VARCHAR(20)     NOT NULL COMMENT 'FAILED/TIMEOUT/MISSED/ABNORMAL',
    status           VARCHAR(20)     NOT NULL DEFAULT 'OPEN' COMMENT 'OPEN/ACKNOWLEDGED/PROCESSING/RECOVERED/CLOSED',
    title            VARCHAR(200)    NOT NULL COMMENT '事故标题',
    summary          VARCHAR(1000)   NOT NULL COMMENT '事故摘要',
    detected_at      DATETIME(3)     NOT NULL COMMENT '异常被检测到的时间',
    created_at       DATETIME(3)     NOT NULL COMMENT '创建时间',
    updated_at       DATETIME(3)     NOT NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_incident_execution_type (job_execution_id, incident_type),
    KEY idx_incident_application_status (application_id, status),
    KEY idx_incident_job_detected (job_id, detected_at),
    CONSTRAINT fk_incident_application
        FOREIGN KEY (application_id) REFERENCES po_application(id),
    CONSTRAINT fk_incident_job
        FOREIGN KEY (job_id) REFERENCES po_monitored_job(id),
    CONSTRAINT fk_incident_execution
        FOREIGN KEY (job_execution_id) REFERENCES po_job_execution(id),
    CONSTRAINT ck_incident_type
        CHECK (incident_type IN ('FAILED', 'TIMEOUT', 'MISSED', 'ABNORMAL')),
    CONSTRAINT ck_incident_status
        CHECK (status IN ('OPEN', 'ACKNOWLEDGED', 'PROCESSING', 'RECOVERED', 'CLOSED'))
) ENGINE=InnoDB COMMENT='PulseOps 事故记录';
