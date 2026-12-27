-- Flyway V9.7：知识库域存量结构对齐

-- 7.1 知识库三表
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

-- 7.2 知识库字典与权限码
INSERT INTO sys_dict_type(id, dict_type, dict_name, description)
SELECT 25, 'knowledge_source_type', '知识来源类型', '知识库文档的来源: 手动录入/文件上传/链接/用例/缺陷/项目文档'
FROM DUAL
WHERE NOT EXISTS(SELECT 1 FROM sys_dict_type WHERE id = 25);
INSERT INTO sys_dict_type(id, dict_type, dict_name, description)
SELECT 26, 'knowledge_doc_status', '知识文档状态', '知识库文档的入库状态'
FROM DUAL
WHERE NOT EXISTS(SELECT 1 FROM sys_dict_type WHERE id = 26);
INSERT INTO sys_dict_data(id, dict_type, dict_label, dict_value, sort_order, css_class)
SELECT 92, 'knowledge_source_type', '手动录入', 'manual', 1, 'tag-green'
FROM DUAL
WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE id = 92);
INSERT INTO sys_dict_data(id, dict_type, dict_label, dict_value, sort_order, css_class)
SELECT 93, 'knowledge_source_type', '文件上传', 'upload', 2, 'tag-blue'
FROM DUAL
WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE id = 93);
INSERT INTO sys_dict_data(id, dict_type, dict_label, dict_value, sort_order, css_class)
SELECT 94, 'knowledge_source_type', '链接抓取', 'url', 3, 'tag-blue'
FROM DUAL
WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE id = 94);
INSERT INTO sys_dict_data(id, dict_type, dict_label, dict_value, sort_order, css_class)
SELECT 95, 'knowledge_source_type', '用例沉淀', 'case', 4, 'tag-orange'
FROM DUAL
WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE id = 95);
INSERT INTO sys_dict_data(id, dict_type, dict_label, dict_value, sort_order, css_class)
SELECT 96, 'knowledge_source_type', '缺陷沉淀', 'defect', 5, 'tag-red'
FROM DUAL
WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE id = 96);
INSERT INTO sys_dict_data(id, dict_type, dict_label, dict_value, sort_order, css_class)
SELECT 97, 'knowledge_source_type', '项目文档', 'doc', 6, 'tag-gray'
FROM DUAL
WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE id = 97);
INSERT INTO sys_dict_data(id, dict_type, dict_label, dict_value, sort_order, css_class)
SELECT 98, 'knowledge_doc_status', '待处理', 'pending', 1, 'tag-gray'
FROM DUAL
WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE id = 98);
INSERT INTO sys_dict_data(id, dict_type, dict_label, dict_value, sort_order, css_class)
SELECT 99, 'knowledge_doc_status', '处理中', 'processing', 2, 'tag-blue'
FROM DUAL
WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE id = 99);
INSERT INTO sys_dict_data(id, dict_type, dict_label, dict_value, sort_order, css_class)
SELECT 100, 'knowledge_doc_status', '就绪', 'ready', 3, 'tag-green'
FROM DUAL
WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE id = 100);
INSERT INTO sys_dict_data(id, dict_type, dict_label, dict_value, sort_order, css_class)
SELECT 101, 'knowledge_doc_status', '失败', 'failed', 4, 'tag-red'
FROM DUAL
WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE id = 101);
INSERT INTO sys_permission(id, permission_code, permission_name, resource_type, parent_id, sort_order, status)
SELECT 36, 'test:knowledge', '知识库管理', 'menu', NULL, 12, 1
FROM DUAL
WHERE NOT EXISTS(SELECT 1 FROM sys_permission WHERE id = 36);
INSERT INTO sys_permission(id, permission_code, permission_name, resource_type, parent_id, sort_order, status)
SELECT 37, 'test:knowledge:read', '知识库查看', 'api', 36, 1, 1
FROM DUAL
WHERE NOT EXISTS(SELECT 1 FROM sys_permission WHERE id = 37);
INSERT INTO sys_permission(id, permission_code, permission_name, resource_type, parent_id, sort_order, status)
SELECT 38, 'test:knowledge:write', '知识库维护', 'api', 36, 2, 1
FROM DUAL
WHERE NOT EXISTS(SELECT 1 FROM sys_permission WHERE id = 38);
INSERT INTO sys_permission(id, permission_code, permission_name, resource_type, parent_id, sort_order, status)
SELECT 39, 'test:knowledge:search', '知识库检索', 'api', 36, 3, 1
FROM DUAL
WHERE NOT EXISTS(SELECT 1 FROM sys_permission WHERE id = 39);
INSERT INTO sys_role_permission(id, role_id, permission_id)
SELECT 36, 1, 36
FROM DUAL
WHERE NOT EXISTS(SELECT 1 FROM sys_role_permission WHERE id = 36);
INSERT INTO sys_role_permission(id, role_id, permission_id)
SELECT 37, 1, 37
FROM DUAL
WHERE NOT EXISTS(SELECT 1 FROM sys_role_permission WHERE id = 37);
INSERT INTO sys_role_permission(id, role_id, permission_id)
SELECT 38, 1, 38
FROM DUAL
WHERE NOT EXISTS(SELECT 1 FROM sys_role_permission WHERE id = 38);
INSERT INTO sys_role_permission(id, role_id, permission_id)
SELECT 39, 1, 39
FROM DUAL
WHERE NOT EXISTS(SELECT 1 FROM sys_role_permission WHERE id = 39);
