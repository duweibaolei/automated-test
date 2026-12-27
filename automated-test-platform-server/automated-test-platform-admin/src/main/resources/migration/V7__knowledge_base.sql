-- Flyway V7：知识库域建表

-- 7.1 知识库
CREATE TABLE IF NOT EXISTS `knowledge_base`
(
    `id`          bigint       NOT NULL COMMENT '知识库ID',
    `base_code`   varchar(64)  NOT NULL COMMENT '知识库编码',
    `base_name`   varchar(128) NOT NULL COMMENT '知识库名称',
    `description` varchar(512)          DEFAULT NULL COMMENT '知识库描述',
    `status`      tinyint      NOT NULL DEFAULT '1' COMMENT '状态：1-启用、0-禁用',
    `is_delete`   tinyint      NOT NULL DEFAULT '0' COMMENT '逻辑删除：0-未删除、1-已删除',
    `created_at`  datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`  datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_base_code` ((if((`is_delete` = 0), `base_code`, NULL))),
    KEY `idx_status` (`status`),
    KEY `idx_is_delete` (`is_delete`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='知识库';

-- 7.2 知识库文档
CREATE TABLE IF NOT EXISTS `knowledge_document`
(
    `id`               bigint       NOT NULL COMMENT '文档ID',
    `base_id`          bigint       NOT NULL COMMENT '知识库ID',
    `title`            varchar(256) NOT NULL COMMENT '文档标题',
    `source_type`      varchar(32)  NOT NULL DEFAULT 'manual' COMMENT '来源类型：manual/upload/url/case/defect/doc',
    `source_uri`       varchar(512)          DEFAULT NULL COMMENT '来源地址',
    `content_checksum` char(64)     NOT NULL COMMENT '正文SHA-256（十六进制）',
    `char_count`       int          NOT NULL DEFAULT '0' COMMENT '正文字符数',
    `chunk_count`      int          NOT NULL DEFAULT '0' COMMENT '切片数',
    `status`           varchar(16)  NOT NULL DEFAULT 'pending' COMMENT '状态：pending/processing/ready/failed',
    `embedding_model`  varchar(128) NOT NULL DEFAULT '' COMMENT '向量模型名称',
    `dim`              int          NOT NULL DEFAULT '0' COMMENT '向量维度',
    `error_message`    varchar(512)          DEFAULT NULL COMMENT '失败原因',
    `is_delete`        tinyint      NOT NULL DEFAULT '0' COMMENT '逻辑删除：0-未删除、1-已删除',
    `created_at`       datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`       datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_document_checksum` ((if((`is_delete` = 0), `base_id`, NULL)), (
                                        if((`is_delete` = 0), `content_checksum`, NULL))),
    KEY `idx_base_id` (`base_id`),
    KEY `idx_source_type` (`source_type`),
    KEY `idx_status` (`status`),
    KEY `idx_is_delete` (`is_delete`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='知识库文档';

-- 7.3 知识库切片
CREATE TABLE IF NOT EXISTS `knowledge_chunk`
(
    `id`               bigint       NOT NULL COMMENT '切片ID',
    `doc_id`           bigint       NOT NULL COMMENT '文档ID',
    `base_id`          bigint       NOT NULL COMMENT '知识库ID（冗余，供候选集过滤）',
    `chunk_index`      int          NOT NULL COMMENT '切片序号（从0开始）',
    `content`          mediumtext   NOT NULL COMMENT '切片正文',
    `content_checksum` char(64)     NOT NULL COMMENT '切片正文SHA-256（十六进制）',
    `embedding_model`  varchar(128) NOT NULL COMMENT '向量模型名称',
    `dim`              int          NOT NULL COMMENT '向量维度',
    `embedding`        mediumblob   NOT NULL COMMENT '向量：小端 float32 原始字节，长度=dim*4',
    `is_delete`        tinyint      NOT NULL DEFAULT '0' COMMENT '逻辑删除：0-未删除、1-已删除',
    `created_at`       datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`       datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_chunk_index` ((if((`is_delete` = 0), `doc_id`, NULL)), (if((`is_delete` = 0), `chunk_index`, NULL))),
    KEY `idx_base_id` (`base_id`),
    KEY `idx_embedding_model` (`embedding_model`),
    KEY `idx_is_delete` (`is_delete`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='知识库切片';
