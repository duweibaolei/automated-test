-- Flyway V7：知识库域建表
--
-- 向量列存小端 float32 原始字节，长度必须等于 dim * 4；接口传输时使用同字节的 base64
--
-- 幂等约定：同知识库内以 content_checksum 唯一，重复入库复活既有行而不是新增行

-- 9.1 知识库
CREATE TABLE IF NOT EXISTS knowledge_base
(
    id
                BIGINT
                             NOT
                                 NULL
        COMMENT
            '知识库ID',
    base_code
                VARCHAR(64)  NOT NULL COMMENT '知识库编码',
    base_name   VARCHAR(128) NOT NULL COMMENT '知识库名称',
    description VARCHAR(512) DEFAULT NULL COMMENT '知识库描述',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1-启用、0-禁用',
    is_delete TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除、1-已删除',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY
        (
         id
            ),
    UNIQUE KEY uk_base_code
        (
            (
         IF
         (
                 is_delete =
                 0,
                 base_code,
                 NULL
         ))),
    KEY idx_status
        (
         status
            ),
    KEY idx_is_delete
        (
         is_delete
            )
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='知识库';

-- 9.2 知识库文档
CREATE TABLE IF NOT EXISTS knowledge_document
(
    id
                     BIGINT
                                  NOT
                                      NULL
        COMMENT
            '文档ID',
    base_id
                     BIGINT
                                  NOT
                                      NULL
        COMMENT
            '知识库ID',
    title
                     VARCHAR(256) NOT NULL COMMENT '文档标题',
    source_type      VARCHAR(32)  NOT NULL DEFAULT 'manual' COMMENT '来源类型：manual/upload/url/case/defect/doc',
    source_uri       VARCHAR(512)          DEFAULT NULL COMMENT '来源地址',
    content_checksum CHAR(64)     NOT NULL COMMENT '正文SHA-256（十六进制）',
    char_count INT NOT NULL DEFAULT 0 COMMENT '正文字符数',
    chunk_count INT NOT NULL DEFAULT 0 COMMENT '切片数',
    status           VARCHAR(16)  NOT NULL DEFAULT 'pending' COMMENT '状态：pending/processing/ready/failed',
    embedding_model  VARCHAR(128) NOT NULL DEFAULT '' COMMENT '向量模型名称',
    dim INT NOT NULL DEFAULT 0 COMMENT '向量维度',
    error_message    VARCHAR(512)          DEFAULT NULL COMMENT '失败原因',
    is_delete TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除、1-已删除',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY
        (
         id
            ),
    UNIQUE KEY uk_document_checksum
        (
            (
         IF
         (
                 is_delete =
                 0,
                 base_id,
                 NULL
         )),
            (
         IF
         (
                 is_delete =
                 0,
                 content_checksum,
                 NULL
         ))),
    KEY idx_base_id
        (
         base_id
            ),
    KEY idx_source_type
        (
         source_type
            ),
    KEY idx_status
        (
         status
            ),
    KEY idx_is_delete
        (
         is_delete
            )
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='知识库文档';

-- 9.3 知识库切片
CREATE TABLE IF NOT EXISTS knowledge_chunk
(
    id
                    BIGINT
                                 NOT
                                     NULL
        COMMENT
            '切片ID',
    doc_id
                    BIGINT
                                 NOT
                                     NULL
        COMMENT
            '文档ID',
    base_id
                    BIGINT
                                 NOT
                                     NULL
        COMMENT
            '知识库ID（冗余，供候选集过滤）',
    chunk_index
                    INT
                                 NOT
                                     NULL
        COMMENT
            '切片序号（从0开始）',
    content
                    MEDIUMTEXT
                                 NOT
                                     NULL
        COMMENT
            '切片正文',
    content_checksum
                    CHAR(64)     NOT NULL COMMENT '切片正文SHA-256（十六进制）',
    embedding_model VARCHAR(128) NOT NULL COMMENT '向量模型名称',
    dim INT NOT NULL COMMENT '向量维度',
    embedding MEDIUMBLOB NOT NULL COMMENT '向量：小端 float32 原始字节，长度=dim*4',
    is_delete TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除、1-已删除',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY
        (
         id
            ),
    UNIQUE KEY uk_chunk_index
        (
            (
         IF
         (
                 is_delete =
                 0,
                 doc_id,
                 NULL
         )),
            (
         IF
         (
                 is_delete =
                 0,
                 chunk_index,
                 NULL
         ))),
    KEY idx_base_id
        (
         base_id
            ),
    KEY idx_embedding_model
        (
         embedding_model
            ),
    KEY idx_is_delete
        (
         is_delete
            )
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='知识库切片';
