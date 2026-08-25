CREATE DATABASE IF NOT EXISTS pulseops
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_0900_ai_ci;

USE pulseops;

CREATE TABLE IF NOT EXISTS po_application (
    id                   BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '接入应用主键',
    name                 VARCHAR(100)    NOT NULL COMMENT '应用名称',
    description          VARCHAR(500)    NULL COMMENT '应用描述',
    integration_key_hash CHAR(64)        NOT NULL COMMENT 'integrationKey 的 SHA-256 哈希',
    key_prefix           VARCHAR(12)     NOT NULL COMMENT '密钥前缀，用于页面识别',
    status               VARCHAR(20)     NOT NULL DEFAULT 'ENABLED' COMMENT 'ENABLED/DISABLED',
    created_at           DATETIME(3)     NOT NULL COMMENT '创建时间',
    updated_at           DATETIME(3)     NOT NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_application_key_hash (integration_key_hash),
    KEY idx_application_status (status),
    CONSTRAINT ck_application_status CHECK (status IN ('ENABLED', 'DISABLED'))
) ENGINE=InnoDB COMMENT='PulseOps 接入应用';
