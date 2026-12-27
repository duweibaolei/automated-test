-- Flyway V6：智能体域建表

-- 6.1 Agent对话记录
CREATE TABLE IF NOT EXISTS `agent_conversation`
(
    `id`              bigint      NOT NULL COMMENT 'Agent对话ID',
    `session_id`      varchar(64) NOT NULL COMMENT '会话ID',
    `run_id`          varchar(64)          DEFAULT NULL COMMENT '编排运行ID（一次总Agent编排）',
    `role`            varchar(16) NOT NULL COMMENT '角色：user/agent/master/system',
    `content`         text        NOT NULL COMMENT '消息内容',
    `agent_type`      varchar(32)          DEFAULT NULL COMMENT 'Agent类型',
    `sub_results`     json                 DEFAULT NULL COMMENT '子Agent结果',
    `model_version`   varchar(64)          DEFAULT NULL COMMENT 'LLM模型版本',
    `token_usage`     json                 DEFAULT NULL COMMENT 'Token使用量',
    `is_delete`       tinyint     NOT NULL DEFAULT '0' COMMENT '逻辑删除：0-未删除、1-已删除',
    `created_at`      datetime    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`      datetime    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `active_run_role` varchar(81) GENERATED ALWAYS AS ((case
                                                            when ((`is_delete` = 0) and (`run_id` is not null))
                                                                then concat(`run_id`, _utf8mb4':', `role`)
        end)) STORED COMMENT '活动行唯一键：编排运行ID+角色，逻辑删除或过程消息（run_id 为空）为NULL',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_active_run_role` (`active_run_role`),
    KEY `idx_session_id` (`session_id`),
    KEY `idx_run_id` (`run_id`),
    KEY `idx_is_delete` (`is_delete`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='Agent对话记录';

-- 6.2 Agent长期记忆
CREATE TABLE IF NOT EXISTS `agent_memory`
(
    `id`                 bigint       NOT NULL COMMENT 'Agent记忆ID',
    `memory_type`        varchar(32)  NOT NULL COMMENT '记忆类型：pattern/preference/feedback',
    `source_type`        varchar(32)  NOT NULL COMMENT '来源类型：risk_analysis/summary/root_cause/case_generation/manual_mark',
    `source_id`          bigint                DEFAULT NULL COMMENT '来源业务ID',
    `pattern_key`        varchar(255)          DEFAULT NULL COMMENT '模式键（如模块路径）',
    `pattern_value`      mediumtext COMMENT '模式值（自由文本，供语义召回）',
    `confidence`         decimal(5, 2)         DEFAULT NULL COMMENT '置信度',
    `hit_count`          int          NOT NULL DEFAULT '0' COMMENT '命中次数',
    `content_checksum`   char(64)     NOT NULL DEFAULT '' COMMENT '记忆文本SHA-256（十六进制）',
    `embedding_model`    varchar(128) NOT NULL DEFAULT '' COMMENT '向量模型名称',
    `dim`                int          NOT NULL DEFAULT '0' COMMENT '向量维度',
    `embedding`          mediumblob COMMENT '向量：小端 float32 原始字节，长度=dim*4',
    `is_delete`          tinyint      NOT NULL DEFAULT '0' COMMENT '逻辑删除：0-未删除、1-已删除',
    `created_at`         datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`         datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `active_pattern_key` varchar(320) GENERATED ALWAYS AS ((case
                                                                when ((`is_delete` = 0) and (`pattern_key` is not null))
                                                                    then concat(`source_type`, _utf8mb4':', `pattern_key`)
        end)) STORED COMMENT '活动行去重键：来源类型+模式键，逻辑删除或空键为NULL',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_active_pattern` (`active_pattern_key`),
    KEY `idx_pattern_key` (`pattern_key`),
    KEY `idx_source_type_id` (`source_type`, `source_id`),
    KEY `idx_embedding_model` (`embedding_model`),
    KEY `idx_is_delete` (`is_delete`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='Agent长期记忆';

-- 6.3 Agent工具调用记录
CREATE TABLE IF NOT EXISTS `agent_tool_call`
(
    `id`            bigint      NOT NULL COMMENT '工具调用ID',
    `session_id`    varchar(64) NOT NULL COMMENT '会话ID',
    `run_id`        varchar(64)          DEFAULT NULL COMMENT '编排运行ID（一次总Agent编排）',
    `agent_type`    varchar(32) NOT NULL COMMENT 'Agent类型',
    `tool_name`     varchar(64) NOT NULL COMMENT '工具名称',
    `input_hash`    varchar(64)          DEFAULT NULL COMMENT '输入哈希',
    `output_hash`   varchar(64)          DEFAULT NULL COMMENT '输出哈希',
    `latency_ms`    int                  DEFAULT NULL COMMENT '耗时（毫秒）',
    `status`        varchar(16) NOT NULL COMMENT '状态：success/failed/timeout',
    `error_message` text COMMENT '错误信息',
    `is_delete`     tinyint     NOT NULL DEFAULT '0' COMMENT '逻辑删除：0-未删除、1-已删除',
    `created_at`    datetime    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`    datetime    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_session_id` (`session_id`),
    KEY `idx_run_id` (`run_id`),
    KEY `idx_agent_tool` (`agent_type`, `tool_name`),
    KEY `idx_is_delete` (`is_delete`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='Agent工具调用记录';
