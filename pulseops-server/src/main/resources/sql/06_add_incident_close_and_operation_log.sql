USE pulseops;

ALTER TABLE po_incident
    ADD COLUMN close_note VARCHAR(1000) NULL
        COMMENT '事故关闭说明' AFTER recovered_at,
    ADD COLUMN closed_at DATETIME(3) NULL
        COMMENT '事故关闭时间' AFTER close_note;

CREATE TABLE IF NOT EXISTS po_incident_operation_log (
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '操作日志主键',
    application_id  BIGINT UNSIGNED NOT NULL COMMENT '所属接入应用',
    incident_id     BIGINT UNSIGNED NOT NULL COMMENT '事故主键',
    operation_type  VARCHAR(32)     NOT NULL COMMENT 'START_PROCESSING/RECOVER/CLOSE',
    previous_status VARCHAR(20)     NOT NULL COMMENT '操作前事故状态',
    new_status      VARCHAR(20)     NOT NULL COMMENT '操作后事故状态',
    detail          VARCHAR(1000)   NULL COMMENT '恢复证据或关闭说明',
    operated_at     DATETIME(3)     NOT NULL COMMENT '操作时间',
    PRIMARY KEY (id),
    KEY idx_incident_operation_incident_time (incident_id, operated_at),
    KEY idx_incident_operation_application (application_id),
    CONSTRAINT fk_incident_operation_application
        FOREIGN KEY (application_id) REFERENCES po_application(id),
    CONSTRAINT fk_incident_operation_incident
        FOREIGN KEY (incident_id) REFERENCES po_incident(id),
    CONSTRAINT ck_incident_operation_type
        CHECK (operation_type IN ('START_PROCESSING', 'RECOVER', 'CLOSE'))
) ENGINE=InnoDB COMMENT='PulseOps 事故状态操作审计日志';
