-- Flyway V6：智能体域建表

-- 6.1 Agent对话记录
CREATE TABLE IF NOT EXISTS agent_conversation
(
    id
                  BIGINT
                              NOT
                                  NULL
        COMMENT
            'Agent对话ID',
    session_id
                  VARCHAR(64) NOT NULL COMMENT '会话ID',
    run_id        VARCHAR(64) COMMENT '编排运行ID（一次总Agent编排）',
    role          VARCHAR(16) NOT NULL COMMENT '角色：user/agent/master/system',
    content TEXT NOT NULL COMMENT '消息内容',
    agent_type    VARCHAR(32) COMMENT 'Agent类型',
    sub_results JSON COMMENT '子Agent结果',
    model_version VARCHAR(64) COMMENT 'LLM模型版本',
    token_usage JSON COMMENT 'Token使用量',
    is_delete TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除、1-已删除',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY
        (
         id
            ),
    KEY idx_session_id
        (
         session_id
            ),
    KEY idx_run_id
        (
         run_id
            ),
    KEY idx_is_delete
        (
         is_delete
            )
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='Agent对话记录';

-- 6.2 Agent长期记忆
CREATE TABLE IF NOT EXISTS agent_memory
(
    id
                     BIGINT
                                  NOT
                                      NULL
        COMMENT
            'Agent记忆ID',
    memory_type
                     VARCHAR(32)  NOT NULL COMMENT '记忆类型：pattern/preference/feedback',
    source_type      VARCHAR(32)  NOT NULL COMMENT '来源类型：risk_analysis/summary/root_cause/case_generation/manual_mark',
    source_id BIGINT COMMENT '来源业务ID',
    pattern_key      VARCHAR(255) COMMENT '模式键（如模块路径）',
    pattern_value MEDIUMTEXT COMMENT '模式值（自由文本，供语义召回）',
    confidence       DECIMAL(5,
                         2) COMMENT '置信度',
    hit_count INT NOT NULL DEFAULT 0 COMMENT '命中次数',
    content_checksum CHAR(64)     NOT NULL DEFAULT '' COMMENT '记忆文本SHA-256（十六进制）',
    embedding_model  VARCHAR(128) NOT NULL DEFAULT '' COMMENT '向量模型名称',
    dim INT NOT NULL DEFAULT 0 COMMENT '向量维度',
    embedding MEDIUMBLOB NULL COMMENT '向量：小端 float32 原始字节，长度=dim*4',
    is_delete TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除、1-已删除',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY
        (
         id
            ),
    KEY idx_pattern_key
        (
         pattern_key
            ),
    KEY idx_source_type_id
        (
         source_type,
         source_id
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
  DEFAULT CHARSET = utf8mb4 COMMENT ='Agent长期记忆';

-- 6.3 Agent工具调用记录
CREATE TABLE IF NOT EXISTS agent_tool_call
(
    id
                BIGINT
                            NOT
                                NULL
        COMMENT
            '工具调用ID',
    session_id
                VARCHAR(64) NOT NULL COMMENT '会话ID',
    run_id      VARCHAR(64) COMMENT '编排运行ID（一次总Agent编排）',
    agent_type  VARCHAR(32) NOT NULL COMMENT 'Agent类型',
    tool_name   VARCHAR(64) NOT NULL COMMENT '工具名称',
    input_hash  VARCHAR(64) COMMENT '输入哈希',
    output_hash VARCHAR(64) COMMENT '输出哈希',
    latency_ms INT COMMENT '耗时（毫秒）',
    status      VARCHAR(16) NOT NULL COMMENT '状态：success/failed/timeout',
    error_message TEXT COMMENT '错误信息',
    is_delete TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除、1-已删除',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY
        (
         id
            ),
    KEY idx_session_id
        (
         session_id
            ),
    KEY idx_run_id
        (
         run_id
            ),
    KEY idx_agent_tool
        (
         agent_type,
         tool_name
            ),
    KEY idx_is_delete
        (
         is_delete
            )
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='Agent工具调用记录';
