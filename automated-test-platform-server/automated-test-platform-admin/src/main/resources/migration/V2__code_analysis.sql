-- Flyway V2：代码分析域建表

-- 2.1 Git提交记录
CREATE TABLE IF NOT EXISTS `git_commit`
(
    `id`               bigint       NOT NULL COMMENT '提交记录ID',
    `repo_id`          bigint       NOT NULL COMMENT '所属仓库ID',
    `commit_hash`      varchar(40)  NOT NULL COMMENT '提交哈希（SHA-1）',
    `branch`           varchar(128) NOT NULL COMMENT '分支名',
    `author_name`      varchar(64)  NOT NULL COMMENT '提交者姓名',
    `author_email`     varchar(128)          DEFAULT NULL COMMENT '提交者邮箱',
    `commit_message`   text         NOT NULL COMMENT '提交信息',
    `commit_time`      datetime     NOT NULL COMMENT '提交时间',
    `additions`        int          NOT NULL DEFAULT '0' COMMENT '新增行数',
    `deletions`        int          NOT NULL DEFAULT '0' COMMENT '删除行数',
    `changed_files`    int          NOT NULL DEFAULT '0' COMMENT '变更文件数',
    `trigger_source`   varchar(16)  NOT NULL DEFAULT 'auto' COMMENT '触发来源：auto-Webhook自动、manual-手动触发',
    `is_delete`        tinyint      NOT NULL DEFAULT '0' COMMENT '逻辑删除：0-未删除、1-已删除',
    `created_at`       datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`       datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `active_repo_hash` varchar(64) GENERATED ALWAYS AS ((case
                                                             when (`is_delete` = 0)
                                                                 then concat(`repo_id`, _utf8mb4':', `commit_hash`)
        end)) STORED COMMENT '活动行唯一键：仓库ID+提交哈希，逻辑删除后为NULL',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_active_repo_hash` (`active_repo_hash`),
    KEY `idx_branch` (`repo_id`, `branch`),
    KEY `idx_commit_time` (`commit_time`),
    KEY `idx_is_delete` (`is_delete`),
    KEY `idx_repo_hash` (`repo_id`, `commit_hash`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='Git提交记录';

-- 2.2 变更分析
CREATE TABLE IF NOT EXISTS `change_analysis`
(
    `id`                     bigint       NOT NULL COMMENT '分析ID',
    `analysis_no`            varchar(32)  NOT NULL COMMENT '分析编号：CA-YYYYMMDD-NNNN',
    `repo_id`                bigint       NOT NULL COMMENT '仓库ID',
    `branch`                 varchar(128) NOT NULL COMMENT '分支名',
    `start_commit_hash`      varchar(40)           DEFAULT NULL COMMENT '起始Commit（手动分析时指定）',
    `end_commit_hash`        varchar(40)           DEFAULT NULL COMMENT '截止Commit（手动分析时指定）',
    `changed_files`          int                   DEFAULT NULL COMMENT '变更文件数，NULL 表示规模未知',
    `additions`              int                   DEFAULT NULL COMMENT '新增行数，NULL 表示规模未知',
    `deletions`              int                   DEFAULT NULL COMMENT '删除行数，NULL 表示规模未知',
    `diff_patch`             mediumtext COMMENT '引擎补丁文本（3行上下文，落库前已脱敏），旧分析为空',
    `diff_patch_truncated`   tinyint      NOT NULL DEFAULT '0' COMMENT '补丁是否被截断：0-否、1-是',
    `changed_file_list`      json                  DEFAULT NULL COMMENT '变更文件路径列表 JSON，供 AI 与影响关系图使用',
    `trigger_source`         varchar(16)  NOT NULL DEFAULT 'auto' COMMENT '触发来源：auto-Webhook、manual-手动',
    `trigger_user_id`        bigint                DEFAULT NULL COMMENT '手动触发用户ID',
    `risk_level`             varchar(16)  NOT NULL DEFAULT 'low' COMMENT 'AI风险等级：high/medium/low',
    `risk_level_manual`      varchar(16)           DEFAULT NULL COMMENT '手动调整风险等级：high/medium/low',
    `risk_adjust_reason`     text COMMENT '风险等级调整原因',
    `risk_score`             int                   DEFAULT NULL COMMENT '风险分数 0-100，写入时计算，NULL 表示历史数据未评分',
    `risk_factors`           json                  DEFAULT NULL COMMENT '风险因素明细 JSON，与 risk_score 同时写入',
    `ai_summary`             text COMMENT 'AI变更摘要',
    `ai_test_suggestion`     text COMMENT 'AI测试建议',
    `ai_summary_status`      varchar(16)  NOT NULL DEFAULT 'pending' COMMENT 'AI摘要状态：pending-待生成、generated-已生成、unavailable-不可用',
    `ai_summary_error`       varchar(512)          DEFAULT NULL COMMENT 'AI摘要不可用原因',
    `ai_summary_source`      varchar(16)           DEFAULT NULL COMMENT 'AI摘要来源：llm-真实模型、heuristic-服务内启发式，NULL 表示历史数据未记录',
    `manual_description`     text COMMENT '手动补充变更说明',
    `failure_reason`         varchar(512)          DEFAULT NULL COMMENT '失败原因，仅在 status=failed 时有值',
    `case_generation_status` varchar(16)  NOT NULL DEFAULT 'pending' COMMENT 'AI用例生成状态：pending/generating/generated/skipped/failed',
    `case_generation_error`  varchar(512)          DEFAULT NULL COMMENT 'AI用例生成失败或部分失败原因',
    `status`                 varchar(16)  NOT NULL DEFAULT 'pending' COMMENT '状态：pending/running/completed/failed',
    `is_delete`              tinyint      NOT NULL DEFAULT '0' COMMENT '逻辑删除：0-未删除、1-已删除',
    `created_at`             datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`             datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_analysis_no` (`analysis_no`),
    KEY `idx_repo_branch` (`repo_id`, `branch`),
    KEY `idx_trigger_source` (`trigger_source`),
    KEY `idx_status` (`status`),
    KEY `idx_repo_risk_score` (`repo_id`, `risk_score`),
    KEY `idx_status_risk_score` (`status`, `risk_score`),
    KEY `idx_created_at` (`created_at`),
    KEY `idx_is_delete` (`is_delete`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='变更分析';

-- 2.3 变更分析与提交关联
CREATE TABLE IF NOT EXISTS `change_analysis_commit`
(
    `id`          bigint   NOT NULL COMMENT '变更分析与提交关联ID',
    `analysis_id` bigint   NOT NULL COMMENT '分析ID',
    `commit_id`   bigint   NOT NULL COMMENT '提交记录ID',
    `is_delete`   tinyint  NOT NULL DEFAULT '0' COMMENT '逻辑删除：0-未删除、1-已删除',
    `created_at`  datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`  datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_analysis_commit` (`analysis_id`, `commit_id`),
    KEY `idx_commit_id` (`commit_id`),
    KEY `idx_is_delete` (`is_delete`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='变更分析与提交关联';

-- 2.4 影响范围
CREATE TABLE IF NOT EXISTS `affected_scope`
(
    `id`                           bigint       NOT NULL COMMENT '影响范围ID',
    `analysis_id`                  bigint       NOT NULL COMMENT '所属分析ID',
    `scope_type`                   varchar(32)  NOT NULL COMMENT '范围类型：frontend_page/frontend_component/backend_api/backend_service/database_table',
    `scope_name`                   varchar(256) NOT NULL COMMENT '范围名称',
    `scope_path`                   varchar(512)          DEFAULT NULL COMMENT '范围路径/标识',
    `impact_kind`                  varchar(32)           DEFAULT NULL COMMENT '影响类型：changed_file/direct_dependent/transitive_dependent/symbol/changed_symbol',
    `evidence`                     varchar(512)          DEFAULT NULL COMMENT '影响依据',
    `change_type`                  varchar(16)  NOT NULL DEFAULT 'unknown' COMMENT '文件变更类型：added/modified/deleted/renamed/unknown',
    `selected_for_regression`      tinyint      NOT NULL DEFAULT '1' COMMENT '是否选入回归范围：1-是、0-否',
    `selection_source`             varchar(16)  NOT NULL DEFAULT 'auto' COMMENT '条目来源：auto-自动分析、manual-人工新增或覆盖',
    `auto_selected_for_regression` tinyint               DEFAULT NULL COMMENT '自动基线快照，支持恢复自动；人工新增行为 NULL',
    `manual_reason`                varchar(512)          DEFAULT NULL COMMENT '人工调整/新增原因',
    `manual_user_id`               bigint                DEFAULT NULL COMMENT '最后人工操作人 ID',
    `manual_adjusted_at`           datetime              DEFAULT NULL COMMENT '最后人工操作时间',
    `related_files`                json                  DEFAULT NULL COMMENT '关联文件路径列表 JSON，引擎未返回时为空',
    `is_delete`                    tinyint      NOT NULL DEFAULT '0' COMMENT '逻辑删除：0-未删除、1-已删除',
    `created_at`                   datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`                   datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_analysis_id` (`analysis_id`),
    KEY `idx_scope_type` (`scope_type`),
    KEY `idx_is_delete` (`is_delete`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='影响范围';
