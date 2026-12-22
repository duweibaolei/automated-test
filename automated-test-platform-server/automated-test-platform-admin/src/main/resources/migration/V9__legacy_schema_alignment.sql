-- Flyway V9：存量库结构对齐
--
-- 用途：把旧基线建的库补齐到 V1-V8 的最终结构
--
-- 与原始 08 的差异：8.1-8.6、8.9 的 ADD/MODIFY/DROP COLUMN 改为基于 information_schema 的存在性判断
-- 原因：V1-V7 的建表脚本已包含这些列，空库跑完 V1-V8 后再执行本文件必须是安全的空操作
--
-- 存量库接入方式：baseline-version=8，Flyway 标记 V1-V8 已应用，只执行本版本

-- ================================================================
-- 8.1 change_analysis：变更规模与风险评分落库
-- ================================================================
SET @col_exists := (SELECT COUNT(*)
                    FROM information_schema.COLUMNS
                    WHERE TABLE_SCHEMA = DATABASE()
                      AND TABLE_NAME = 'change_analysis'
                      AND COLUMN_NAME = 'changed_files');

SET @ddl := IF(@col_exists = 0,
               'ALTER TABLE change_analysis ADD COLUMN changed_files INT DEFAULT NULL COMMENT ''变更文件数，NULL 表示规模未知'' AFTER end_commit_hash',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

SET @col_exists := (SELECT COUNT(*)
                    FROM information_schema.COLUMNS
                    WHERE TABLE_SCHEMA = DATABASE()
                      AND TABLE_NAME = 'change_analysis'
                      AND COLUMN_NAME = 'additions');

SET @ddl := IF(@col_exists = 0,
               'ALTER TABLE change_analysis ADD COLUMN additions INT DEFAULT NULL COMMENT ''新增行数，NULL 表示规模未知'' AFTER changed_files',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

SET @col_exists := (SELECT COUNT(*)
                    FROM information_schema.COLUMNS
                    WHERE TABLE_SCHEMA = DATABASE()
                      AND TABLE_NAME = 'change_analysis'
                      AND COLUMN_NAME = 'deletions');

SET @ddl := IF(@col_exists = 0,
               'ALTER TABLE change_analysis ADD COLUMN deletions INT DEFAULT NULL COMMENT ''删除行数，NULL 表示规模未知'' AFTER additions',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

SET @col_exists := (SELECT COUNT(*)
                    FROM information_schema.COLUMNS
                    WHERE TABLE_SCHEMA = DATABASE()
                      AND TABLE_NAME = 'change_analysis'
                      AND COLUMN_NAME = 'risk_score');

SET @ddl := IF(@col_exists = 0,
               'ALTER TABLE change_analysis ADD COLUMN risk_score INT DEFAULT NULL COMMENT ''风险分数 0-100，写入时计算，NULL 表示历史数据未评分'' AFTER risk_adjust_reason',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

SET @col_exists := (SELECT COUNT(*)
                    FROM information_schema.COLUMNS
                    WHERE TABLE_SCHEMA = DATABASE()
                      AND TABLE_NAME = 'change_analysis'
                      AND COLUMN_NAME = 'risk_factors');

SET @ddl := IF(@col_exists = 0,
               'ALTER TABLE change_analysis ADD COLUMN risk_factors JSON DEFAULT NULL COMMENT ''风险因素明细 JSON，与 risk_score 同时写入'' AFTER risk_score',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

SET @idx_exists := (SELECT COUNT(*)
                    FROM information_schema.STATISTICS
                    WHERE TABLE_SCHEMA = DATABASE()
                      AND TABLE_NAME = 'change_analysis'
                      AND INDEX_NAME = 'idx_repo_risk_score');

SET @ddl := IF(@idx_exists = 0, 'ALTER TABLE change_analysis ADD INDEX idx_repo_risk_score (repo_id, risk_score)',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

SET @idx_exists := (SELECT COUNT(*)
                    FROM information_schema.STATISTICS
                    WHERE TABLE_SCHEMA = DATABASE()
                      AND TABLE_NAME = 'change_analysis'
                      AND INDEX_NAME = 'idx_status_risk_score');

SET @ddl := IF(@idx_exists = 0, 'ALTER TABLE change_analysis ADD INDEX idx_status_risk_score (status, risk_score)',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

-- ================================================================
-- 8.2 change_analysis：AI 摘要补齐状态
-- ================================================================
SET @col_exists := (SELECT COUNT(*)
                    FROM information_schema.COLUMNS
                    WHERE TABLE_SCHEMA = DATABASE()
                      AND TABLE_NAME = 'change_analysis'
                      AND COLUMN_NAME = 'ai_summary_status');

SET @ddl := IF(@col_exists = 0,
               'ALTER TABLE change_analysis ADD COLUMN ai_summary_status VARCHAR(16) NOT NULL DEFAULT ''pending'' COMMENT ''AI摘要状态：pending-待生成、generated-已生成、unavailable-不可用'' AFTER ai_test_suggestion',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

SET @col_exists := (SELECT COUNT(*)
                    FROM information_schema.COLUMNS
                    WHERE TABLE_SCHEMA = DATABASE()
                      AND TABLE_NAME = 'change_analysis'
                      AND COLUMN_NAME = 'ai_summary_error');

SET @ddl := IF(@col_exists = 0,
               'ALTER TABLE change_analysis ADD COLUMN ai_summary_error VARCHAR(512) DEFAULT NULL COMMENT ''AI摘要不可用原因'' AFTER ai_summary_status',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

-- ================================================================
-- 8.3 change_analysis：diff 补丁持久化
-- ================================================================
SET @col_exists := (SELECT COUNT(*)
                    FROM information_schema.COLUMNS
                    WHERE TABLE_SCHEMA = DATABASE()
                      AND TABLE_NAME = 'change_analysis'
                      AND COLUMN_NAME = 'diff_patch');

SET @ddl := IF(@col_exists = 0,
               'ALTER TABLE change_analysis ADD COLUMN diff_patch MEDIUMTEXT DEFAULT NULL COMMENT ''引擎补丁文本（3行上下文，落库前已脱敏），旧分析为空'' AFTER deletions',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

SET @col_exists := (SELECT COUNT(*)
                    FROM information_schema.COLUMNS
                    WHERE TABLE_SCHEMA = DATABASE()
                      AND TABLE_NAME = 'change_analysis'
                      AND COLUMN_NAME = 'diff_patch_truncated');

SET @ddl := IF(@col_exists = 0,
               'ALTER TABLE change_analysis ADD COLUMN diff_patch_truncated TINYINT NOT NULL DEFAULT 0 COMMENT ''补丁是否被截断：0-否、1-是'' AFTER diff_patch',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

-- ================================================================
-- 8.4 affected_scope：影响类型与影响依据
-- ================================================================
SET @col_exists := (SELECT COUNT(*)
                    FROM information_schema.COLUMNS
                    WHERE TABLE_SCHEMA = DATABASE()
                      AND TABLE_NAME = 'affected_scope'
                      AND COLUMN_NAME = 'impact_kind');

SET @ddl := IF(@col_exists = 0,
               'ALTER TABLE affected_scope ADD COLUMN impact_kind VARCHAR(32) DEFAULT NULL COMMENT ''影响类型：changed_file/direct_dependent/transitive_dependent/symbol/changed_symbol'' AFTER scope_path',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

SET @col_exists := (SELECT COUNT(*)
                    FROM information_schema.COLUMNS
                    WHERE TABLE_SCHEMA = DATABASE()
                      AND TABLE_NAME = 'affected_scope'
                      AND COLUMN_NAME = 'evidence');

SET @ddl := IF(@col_exists = 0,
               'ALTER TABLE affected_scope ADD COLUMN evidence VARCHAR(512) DEFAULT NULL COMMENT ''影响依据'' AFTER impact_kind',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

-- ================================================================
-- 8.5 affected_scope：文件变更类型
-- ================================================================
SET @col_exists := (SELECT COUNT(*)
                    FROM information_schema.COLUMNS
                    WHERE TABLE_SCHEMA = DATABASE()
                      AND TABLE_NAME = 'affected_scope'
                      AND COLUMN_NAME = 'change_type');

SET @ddl := IF(@col_exists = 0,
               'ALTER TABLE affected_scope ADD COLUMN change_type VARCHAR(16) NOT NULL DEFAULT ''unknown'' COMMENT ''文件变更类型：added/modified/deleted/renamed/unknown'' AFTER evidence',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

-- ================================================================
-- 8.6 case_analysis_relation：旧结构迁移
-- 旧结构：affected_type(impacted/need_update/need_new) + resolved
-- 新结构：affected_type(added/modified/deleted/risk_affected) + handling_status
-- ================================================================
SET @handling_exists := (SELECT COUNT(*)
                         FROM information_schema.COLUMNS
                         WHERE TABLE_SCHEMA = DATABASE()
                           AND TABLE_NAME = 'case_analysis_relation'
                           AND COLUMN_NAME = 'handling_status');

SET @ddl := IF(@handling_exists = 0,
               'ALTER TABLE case_analysis_relation ADD COLUMN handling_status VARCHAR(16) DEFAULT NULL COMMENT ''处理状态：pending-待处理、tested-已测试、bypassed-已绕过'' AFTER affected_type',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

SET @resolved_exists := (SELECT COUNT(*)
                         FROM information_schema.COLUMNS
                         WHERE TABLE_SCHEMA = DATABASE()
                           AND TABLE_NAME = 'case_analysis_relation'
                           AND COLUMN_NAME = 'resolved');

SET @ddl := IF(@resolved_exists > 0,
               'UPDATE case_analysis_relation SET handling_status=CASE WHEN resolved=1 THEN ''tested'' ELSE ''pending'' END WHERE handling_status IS NULL',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

-- 旧受影响类型值统一归档到新枚举；本段不依赖 resolved，可安全重复执行
UPDATE case_analysis_relation
SET affected_type=CASE affected_type
                      WHEN 'impacted' THEN 'modified'
                      WHEN 'need_update' THEN 'modified'
                      WHEN 'need_new' THEN 'added'
                      ELSE affected_type END
WHERE affected_type IN ('impacted', 'need_update', 'need_new');

ALTER TABLE case_analysis_relation
    MODIFY COLUMN affected_type VARCHAR(32) NOT NULL DEFAULT 'modified' COMMENT '影响类型：added-新增影响、modified-修改影响、deleted-删除影响、risk_affected-风险影响';

SET @idx_exists := (SELECT COUNT(*)
                    FROM information_schema.STATISTICS
                    WHERE TABLE_SCHEMA = DATABASE()
                      AND TABLE_NAME = 'case_analysis_relation'
                      AND INDEX_NAME = 'idx_handling_status');

SET @ddl := IF(@idx_exists = 0, 'ALTER TABLE case_analysis_relation ADD INDEX idx_handling_status (handling_status)',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

SET @ddl := IF(@resolved_exists > 0, 'ALTER TABLE case_analysis_relation DROP COLUMN resolved', 'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

-- ================================================================
-- 8.7 case_scope_relation：缺失表补建
-- 原始 08 要求重跑 03；接入 Flyway 后存量库通过 baseline 跳过 V3，故此处保留一份带 IF NOT EXISTS 的定义
-- ================================================================
CREATE TABLE IF NOT EXISTS case_scope_relation
(
    id         BIGINT      NOT NULL COMMENT '匹配规则ID',
    case_id    BIGINT      NOT NULL COMMENT '用例ID',
    scope_type VARCHAR(32) NOT NULL COMMENT '范围类型：frontend_page/frontend_component/backend_api/backend_service/database_table',
    scope_path_pattern VARCHAR(512) NOT NULL COMMENT '范围路径模式：精确值或以*结尾的前缀',
    is_delete  TINYINT     NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除、1-已删除',
    created_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_case_scope (case_id, scope_type, scope_path_pattern),
    KEY idx_scope_type (scope_type),
    KEY idx_is_delete (is_delete)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='用例与影响范围匹配规则';

-- ================================================================
-- 8.8 sys_dict_data：affected_type 字典旧值修正
-- ================================================================
UPDATE sys_dict_data
SET dict_label='新增影响',
    dict_value='added',
    sort_order=1,
    css_class='tag-blue'
WHERE id = 43
  AND dict_type = 'affected_type';

UPDATE sys_dict_data
SET dict_label='修改影响',
    dict_value='modified',
    sort_order=2,
    css_class='tag-orange'
WHERE id = 44
  AND dict_type = 'affected_type';

UPDATE sys_dict_data
SET dict_label='删除影响',
    dict_value='deleted',
    sort_order=3,
    css_class='tag-red'
WHERE id = 45
  AND dict_type = 'affected_type';

INSERT INTO sys_dict_data(id, dict_type, dict_label, dict_value, sort_order, css_class)
SELECT 90, 'affected_type', '风险影响', 'risk_affected', 4, 'tag-orange'
WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE id = 90);

-- ================================================================
-- 8.9 agent_conversation：编排运行 ID
-- ================================================================
SET @col_exists := (SELECT COUNT(*)
                    FROM information_schema.COLUMNS
                    WHERE TABLE_SCHEMA = DATABASE()
                      AND TABLE_NAME = 'agent_conversation'
                      AND COLUMN_NAME = 'run_id');

SET @ddl := IF(@col_exists = 0,
               'ALTER TABLE agent_conversation ADD COLUMN run_id VARCHAR(64) DEFAULT NULL COMMENT ''编排运行ID（一次总Agent编排）'' AFTER session_id',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

SET @idx_exists := (SELECT COUNT(*)
                    FROM information_schema.STATISTICS
                    WHERE TABLE_SCHEMA = DATABASE()
                      AND TABLE_NAME = 'agent_conversation'
                      AND INDEX_NAME = 'idx_run_id');

SET @ddl := IF(@idx_exists = 0, 'ALTER TABLE agent_conversation ADD INDEX idx_run_id (run_id)', 'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

-- ================================================================
-- 8.10 注释对齐（可选）
-- ================================================================
ALTER TABLE agent_conversation
    MODIFY COLUMN role VARCHAR(16) NOT NULL COMMENT '角色：user/agent/master/system';

ALTER TABLE agent_memory
    MODIFY COLUMN source_type VARCHAR(32) NOT NULL COMMENT '来源类型：risk_analysis/summary/root_cause/case_generation/manual_mark';

ALTER TABLE case_scope_relation
    MODIFY COLUMN scope_type VARCHAR(32) NOT NULL COMMENT '范围类型：frontend_page/frontend_component/backend_api/backend_service/database_table',
    MODIFY COLUMN scope_path_pattern VARCHAR(512) NOT NULL COMMENT '范围路径模式：精确值或以*结尾的前缀',
    MODIFY COLUMN is_delete TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除、1-已删除',
    MODIFY COLUMN created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    MODIFY COLUMN updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间';

-- ================================================================
-- 8.11 任务管理权限码（S4 批次 A）
-- ================================================================
INSERT INTO sys_permission(id, permission_code, permission_name, resource_type, parent_id, sort_order, status)
SELECT 22, 'test:task', '任务管理', 'menu', NULL, 8, 1
WHERE NOT EXISTS(SELECT 1 FROM sys_permission WHERE id = 22);

INSERT INTO sys_permission(id, permission_code, permission_name, resource_type, parent_id, sort_order, status)
SELECT 23, 'test:task:read', '任务查看', 'api', 22, 1, 1
WHERE NOT EXISTS(SELECT 1 FROM sys_permission WHERE id = 23);

INSERT INTO sys_permission(id, permission_code, permission_name, resource_type, parent_id, sort_order, status)
SELECT 24, 'test:task:write', '任务维护', 'api', 22, 2, 1
WHERE NOT EXISTS(SELECT 1 FROM sys_permission WHERE id = 24);

INSERT INTO sys_role_permission(id, role_id, permission_id)
SELECT 22, 1, 22
FROM DUAL
WHERE NOT EXISTS(SELECT 1 FROM sys_role_permission WHERE id = 22);

INSERT INTO sys_role_permission(id, role_id, permission_id)
SELECT 23, 1, 23
FROM DUAL
WHERE NOT EXISTS(SELECT 1 FROM sys_role_permission WHERE id = 23);

INSERT INTO sys_role_permission(id, role_id, permission_id)
SELECT 24, 1, 24
FROM DUAL
WHERE NOT EXISTS(SELECT 1 FROM sys_role_permission WHERE id = 24);

-- ================================================================
-- 8.12 报告管理权限码（S4 批次 C）
-- ================================================================
INSERT INTO sys_permission(id, permission_code, permission_name, resource_type, parent_id, sort_order, status)
SELECT 25, 'test:report', '报告管理', 'menu', NULL, 9, 1
WHERE NOT EXISTS(SELECT 1 FROM sys_permission WHERE id = 25);

INSERT INTO sys_permission(id, permission_code, permission_name, resource_type, parent_id, sort_order, status)
SELECT 26, 'test:report:read', '报告查看', 'api', 25, 1, 1
WHERE NOT EXISTS(SELECT 1 FROM sys_permission WHERE id = 26);

INSERT INTO sys_role_permission(id, role_id, permission_id)
SELECT 25, 1, 25
FROM DUAL
WHERE NOT EXISTS(SELECT 1 FROM sys_role_permission WHERE id = 25);

INSERT INTO sys_role_permission(id, role_id, permission_id)
SELECT 26, 1, 26
FROM DUAL
WHERE NOT EXISTS(SELECT 1 FROM sys_role_permission WHERE id = 26);

-- ================================================================
-- 8.13 环境变量敏感标识（TD-125 执行上下文）
-- ================================================================
SET @col_exists := (SELECT COUNT(*)
                    FROM information_schema.COLUMNS
                    WHERE TABLE_SCHEMA = DATABASE()
                      AND TABLE_NAME = 'env_variable'
                      AND COLUMN_NAME = 'is_secret');

SET @ddl := IF(@col_exists = 0,
               'ALTER TABLE env_variable ADD COLUMN is_secret TINYINT NOT NULL DEFAULT 0 COMMENT ''是否敏感变量：0-否、1-是'' AFTER description',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

-- ================================================================
-- 8.14 用例与测试数据集关联表（TD-125 执行上下文）
-- ================================================================
CREATE TABLE IF NOT EXISTS case_data_set_relation
(
    id          BIGINT   NOT NULL COMMENT '关联ID',
    case_id     BIGINT   NOT NULL COMMENT '用例ID',
    data_set_id BIGINT   NOT NULL COMMENT '数据集ID',
    is_delete   TINYINT  NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除、1-已删除',
    created_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_case_dataset (case_id, data_set_id),
    KEY idx_data_set_id (data_set_id),
    KEY idx_is_delete (is_delete)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='用例与测试数据集关联';

-- ================================================================
-- 8.15 环境变量全局唯一性修复
-- 执行前先确认没有重复的 (COALESCE(env_id,0), var_key)
-- ================================================================
SET @idx_exists := (SELECT COUNT(*)
                    FROM information_schema.STATISTICS
                    WHERE TABLE_SCHEMA = DATABASE()
                      AND TABLE_NAME = 'env_variable'
                      AND INDEX_NAME = 'uk_env_key');

SET @old_idx_exists := (SELECT COUNT(*)
                        FROM information_schema.STATISTICS
                        WHERE TABLE_SCHEMA = DATABASE()
                          AND TABLE_NAME = 'env_variable'
                          AND INDEX_NAME = 'uk_env_key'
                          AND (EXPRESSION IS NULL OR EXPRESSION = ''));

SET @ddl := CASE
                WHEN @old_idx_exists > 0
                    THEN 'ALTER TABLE env_variable DROP INDEX uk_env_key, ADD UNIQUE KEY uk_env_key ((COALESCE(env_id, 0)), var_key)'
                WHEN @idx_exists = 0
                    THEN 'ALTER TABLE env_variable ADD UNIQUE KEY uk_env_key ((COALESCE(env_id, 0)), var_key)'
                ELSE 'SELECT 1' END;

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

-- ================================================================
-- 8.16 任务级失败原因（TD-123）
-- ================================================================
SET @failure_col_exists := (SELECT COUNT(*)
                            FROM information_schema.COLUMNS
                            WHERE TABLE_SCHEMA = DATABASE()
                              AND TABLE_NAME = 'test_task'
                              AND COLUMN_NAME = 'failure_reason');

SET @ddl := IF(@failure_col_exists = 0,
               'ALTER TABLE test_task ADD COLUMN failure_reason VARCHAR(512) DEFAULT NULL COMMENT ''任务级失败原因（如派发失败/节点全部离线）'' AFTER duration_ms',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

-- ================================================================
-- 8.17 敏感环境变量加密扩容（TD-143 最小版）
-- ================================================================
SET @var_len := (SELECT CHARACTER_MAXIMUM_LENGTH
                 FROM information_schema.COLUMNS
                 WHERE TABLE_SCHEMA = DATABASE()
                   AND TABLE_NAME = 'env_variable'
                   AND COLUMN_NAME = 'var_value');

SET @var_comment := (SELECT COLUMN_COMMENT
                     FROM information_schema.COLUMNS
                     WHERE TABLE_SCHEMA = DATABASE()
                       AND TABLE_NAME = 'env_variable'
                       AND COLUMN_NAME = 'var_value');

SET @ddl := IF(@var_len IS NOT NULL AND (@var_len < 1024 OR @var_comment <> '变量值（敏感变量存 v1: 前缀 AES-GCM 密文）'),
               'ALTER TABLE env_variable MODIFY COLUMN var_value VARCHAR(1024) NOT NULL COMMENT ''变量值（敏感变量存 v1: 前缀 AES-GCM 密文）''',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

-- ================================================================
-- 8.18 定时任务下次触发时间（TD-150 多实例原子抢占）
-- ================================================================
SET @next_fire_col_exists := (SELECT COUNT(*)
                              FROM information_schema.COLUMNS
                              WHERE TABLE_SCHEMA = DATABASE()
                                AND TABLE_NAME = 'test_task'
                                AND COLUMN_NAME = 'next_fire_time');

SET @ddl := IF(@next_fire_col_exists = 0,
               'ALTER TABLE test_task ADD COLUMN next_fire_time DATETIME DEFAULT NULL COMMENT ''下次触发时间（定时模板），多实例原子抢占用'' AFTER schedule_cron',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

-- ================================================================
-- 8.19 测试报告任务维度唯一索引（TD-129 报告幂等）
-- ================================================================
SET @report_task_idx_exists := (SELECT COUNT(*)
                                FROM information_schema.STATISTICS
                                WHERE TABLE_SCHEMA = DATABASE()
                                  AND TABLE_NAME = 'test_report'
                                  AND INDEX_NAME = 'uk_task_id_active');

SET @ddl := IF(@report_task_idx_exists = 0,
               'ALTER TABLE test_report ADD UNIQUE KEY uk_task_id_active ((IF(is_delete=0, task_id, NULL)))',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

-- ================================================================
-- 8.20 质量日统计环境/浏览器维度（TD-130 日统计维度）
-- ================================================================
SET @stat_env_col_exists := (SELECT COUNT(*)
                             FROM information_schema.COLUMNS
                             WHERE TABLE_SCHEMA = DATABASE()
                               AND TABLE_NAME = 'quality_daily_stats'
                               AND COLUMN_NAME = 'env_id');

SET @ddl := IF(@stat_env_col_exists = 0,
               'ALTER TABLE quality_daily_stats ADD COLUMN env_id BIGINT NOT NULL DEFAULT 0 COMMENT ''执行环境ID，0-未指定'' AFTER stat_date',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

SET @stat_env_name_col_exists := (SELECT COUNT(*)
                                  FROM information_schema.COLUMNS
                                  WHERE TABLE_SCHEMA = DATABASE()
                                    AND TABLE_NAME = 'quality_daily_stats'
                                    AND COLUMN_NAME = 'env_name');

SET @ddl := IF(@stat_env_name_col_exists = 0,
               'ALTER TABLE quality_daily_stats ADD COLUMN env_name VARCHAR(128) DEFAULT NULL COMMENT ''执行环境名称快照'' AFTER env_id',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

SET @stat_browser_col_exists := (SELECT COUNT(*)
                                 FROM information_schema.COLUMNS
                                 WHERE TABLE_SCHEMA = DATABASE()
                                   AND TABLE_NAME = 'quality_daily_stats'
                                   AND COLUMN_NAME = 'browser_type');

SET @ddl := IF(@stat_browser_col_exists = 0,
               'ALTER TABLE quality_daily_stats ADD COLUMN browser_type VARCHAR(32) NOT NULL DEFAULT ''unknown'' COMMENT ''浏览器类型'' AFTER env_name',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

SET @old_stat_idx_exists := (SELECT COUNT(*)
                             FROM information_schema.STATISTICS
                             WHERE TABLE_SCHEMA = DATABASE()
                               AND TABLE_NAME = 'quality_daily_stats'
                               AND INDEX_NAME = 'uk_stat_date');

SET @ddl := IF(@old_stat_idx_exists > 0, 'ALTER TABLE quality_daily_stats DROP INDEX uk_stat_date', 'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

SET @stat_dim_idx_exists := (SELECT COUNT(*)
                             FROM information_schema.STATISTICS
                             WHERE TABLE_SCHEMA = DATABASE()
                               AND TABLE_NAME = 'quality_daily_stats'
                               AND INDEX_NAME = 'uk_stat_dimension');

SET @ddl := IF(@stat_dim_idx_exists = 0,
               'ALTER TABLE quality_daily_stats ADD UNIQUE KEY uk_stat_dimension (stat_date, env_id, browser_type)',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

-- ================================================================
-- 8.21 报告维护权限码（报告发布与手动结论）
-- ================================================================
INSERT INTO sys_permission(id, permission_code, permission_name, resource_type, parent_id, sort_order, status)
SELECT 27, 'test:report:write', '报告维护', 'api', 25, 2, 1
WHERE NOT EXISTS(SELECT 1 FROM sys_permission WHERE id = 27);

INSERT INTO sys_role_permission(id, role_id, permission_id)
SELECT 27, 1, 27
FROM DUAL
WHERE NOT EXISTS(SELECT 1 FROM sys_role_permission WHERE id = 27);

-- ================================================================
-- 8.22 链路分析 / 变更质量下钻统计表（TD-156）
-- ================================================================
CREATE TABLE IF NOT EXISTS link_quality_stat
(
    id              BIGINT        NOT NULL COMMENT '链路质量统计ID',
    link_id         BIGINT        NOT NULL COMMENT '链路ID',
    link_no         VARCHAR(32)   NOT NULL COMMENT '链路编号快照',
    link_name       VARCHAR(256)  NOT NULL COMMENT '链路名称快照',
    report_id       BIGINT        NOT NULL COMMENT '报告ID',
    task_id         BIGINT        NOT NULL COMMENT '任务ID',
    executed_cases  INT           NOT NULL DEFAULT 0 COMMENT '执行用例数',
    failed_cases    INT           NOT NULL DEFAULT 0 COMMENT '失败用例数',
    pass_rate       DECIMAL(5, 2) NOT NULL DEFAULT 0.00 COMMENT '链路通过率(%)',
    avg_duration_ms BIGINT        NOT NULL DEFAULT 0 COMMENT '平均执行耗时（毫秒）',
    stat_date       DATE          NOT NULL COMMENT '统计日期',
    is_delete       TINYINT       NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除、1-已删除',
    created_at      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_link_report (link_id, report_id),
    KEY idx_report_id (report_id),
    KEY idx_link_id (link_id),
    KEY idx_is_delete (is_delete)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='链路质量统计';

CREATE TABLE IF NOT EXISTS link_node_quality_stat
(
    id              BIGINT        NOT NULL COMMENT '链路节点质量统计ID',
    link_id         BIGINT        NOT NULL COMMENT '链路ID',
    link_node_id    BIGINT        NOT NULL COMMENT '链路节点ID',
    node_order      INT           NOT NULL COMMENT '节点顺序',
    node_type       VARCHAR(32)   NOT NULL COMMENT '节点类型',
    node_name       VARCHAR(256)  NOT NULL COMMENT '节点名称快照',
    report_id       BIGINT        NOT NULL COMMENT '报告ID',
    executed_cases  INT           NOT NULL DEFAULT 0 COMMENT '执行用例数',
    passed_cases    INT           NOT NULL DEFAULT 0 COMMENT '通过用例数',
    failed_cases    INT           NOT NULL DEFAULT 0 COMMENT '失败用例数',
    pass_rate       DECIMAL(5, 2) NOT NULL DEFAULT 0.00 COMMENT '节点通过率(%)',
    avg_duration_ms BIGINT        NOT NULL DEFAULT 0 COMMENT '平均执行耗时（毫秒）',
    stat_date       DATE          NOT NULL COMMENT '统计日期',
    is_delete       TINYINT       NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除、1-已删除',
    created_at      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_node_report (link_node_id, report_id),
    KEY idx_link_report (link_id, report_id),
    KEY idx_report_id (report_id),
    KEY idx_is_delete (is_delete)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='链路节点质量统计';

CREATE TABLE IF NOT EXISTS change_case_quality_stat
(
    id              BIGINT        NOT NULL COMMENT '变更用例质量统计ID',
    analysis_id     BIGINT        NOT NULL COMMENT '变更分析ID',
    case_id         BIGINT        NOT NULL COMMENT '用例ID',
    case_no         VARCHAR(32)            DEFAULT NULL COMMENT '用例编号快照',
    case_name       VARCHAR(256)           DEFAULT NULL COMMENT '用例名称快照',
    report_id       BIGINT                 DEFAULT NULL COMMENT '触发统计的报告ID',
    execution_count INT           NOT NULL DEFAULT 0 COMMENT '执行次数',
    passed_count    INT           NOT NULL DEFAULT 0 COMMENT '通过次数',
    failed_count    INT           NOT NULL DEFAULT 0 COMMENT '失败次数',
    pass_rate       DECIMAL(5, 2) NOT NULL DEFAULT 0.00 COMMENT '用例通过率(%)',
    defect_count    INT           NOT NULL DEFAULT 0 COMMENT '关联缺陷数',
    stat_date       DATE          NOT NULL COMMENT '统计日期',
    is_delete       TINYINT       NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除、1-已删除',
    created_at      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_analysis_case (analysis_id, case_id),
    KEY idx_analysis_id (analysis_id),
    KEY idx_report_id (report_id),
    KEY idx_is_delete (is_delete)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='变更用例质量统计';

-- ================================================================
-- 8.23 agent_tool_call：编排运行 ID
-- ================================================================
SET @agent_tool_run_col_exists := (SELECT COUNT(*)
                                   FROM information_schema.COLUMNS
                                   WHERE TABLE_SCHEMA = DATABASE()
                                     AND TABLE_NAME = 'agent_tool_call'
                                     AND COLUMN_NAME = 'run_id');

SET @ddl := IF(@agent_tool_run_col_exists = 0,
               'ALTER TABLE agent_tool_call ADD COLUMN run_id VARCHAR(64) DEFAULT NULL COMMENT ''编排运行ID（一次总Agent编排）'' AFTER session_id',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

SET @agent_tool_run_idx_exists := (SELECT COUNT(*)
                                   FROM information_schema.STATISTICS
                                   WHERE TABLE_SCHEMA = DATABASE()
                                     AND TABLE_NAME = 'agent_tool_call'
                                     AND INDEX_NAME = 'idx_run_id');

SET @ddl := IF(@agent_tool_run_idx_exists = 0, 'ALTER TABLE agent_tool_call ADD INDEX idx_run_id (run_id)', 'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

-- ================================================================
-- 8.24 Agent 编排权限码（读写）
-- ================================================================
INSERT INTO sys_permission(id, permission_code, permission_name, resource_type, parent_id, sort_order, status)
SELECT 28, 'test:agent:read', 'Agent 编排查看', 'api', NULL, 1, 1
WHERE NOT EXISTS(SELECT 1 FROM sys_permission WHERE id = 28);

INSERT INTO sys_permission(id, permission_code, permission_name, resource_type, parent_id, sort_order, status)
SELECT 29, 'test:agent:write', 'Agent 编排触发', 'api', NULL, 2, 1
WHERE NOT EXISTS(SELECT 1 FROM sys_permission WHERE id = 29);

INSERT INTO sys_role_permission(id, role_id, permission_id)
SELECT 28, 1, 28
FROM DUAL
WHERE NOT EXISTS(SELECT 1 FROM sys_role_permission WHERE id = 28);

INSERT INTO sys_role_permission(id, role_id, permission_id)
SELECT 29, 1, 29
FROM DUAL
WHERE NOT EXISTS(SELECT 1 FROM sys_role_permission WHERE id = 29);

-- ================================================================
-- 8.25 Agent 会话历史与记忆权限码（菜单/接口/按钮）
-- ================================================================
INSERT INTO sys_permission(id, permission_code, permission_name, resource_type, parent_id, sort_order, status)
SELECT 30, 'test:conversation', 'Agent 会话历史', 'menu', NULL, 10, 1
WHERE NOT EXISTS(SELECT 1 FROM sys_permission WHERE id = 30);

INSERT INTO sys_permission(id, permission_code, permission_name, resource_type, parent_id, sort_order, status)
SELECT 31, 'test:conversation:read', '会话查看', 'api', 30, 1, 1
WHERE NOT EXISTS(SELECT 1 FROM sys_permission WHERE id = 31);

INSERT INTO sys_permission(id, permission_code, permission_name, resource_type, parent_id, sort_order, status)
SELECT 32, 'test:conversation:detail', '会话详情', 'button', 30, 2, 1
WHERE NOT EXISTS(SELECT 1 FROM sys_permission WHERE id = 32);

INSERT INTO sys_permission(id, permission_code, permission_name, resource_type, parent_id, sort_order, status)
SELECT 33, 'test:memory', 'Agent 记忆', 'menu', NULL, 11, 1
WHERE NOT EXISTS(SELECT 1 FROM sys_permission WHERE id = 33);

INSERT INTO sys_permission(id, permission_code, permission_name, resource_type, parent_id, sort_order, status)
SELECT 34, 'test:memory:read', '记忆查看', 'api', 33, 1, 1
WHERE NOT EXISTS(SELECT 1 FROM sys_permission WHERE id = 34);

INSERT INTO sys_permission(id, permission_code, permission_name, resource_type, parent_id, sort_order, status)
SELECT 35, 'test:memory:detail', '记忆详情', 'button', 33, 2, 1
WHERE NOT EXISTS(SELECT 1 FROM sys_permission WHERE id = 35);

INSERT INTO sys_role_permission(id, role_id, permission_id)
SELECT 30, 1, 30
FROM DUAL
WHERE NOT EXISTS(SELECT 1 FROM sys_role_permission WHERE id = 30);

INSERT INTO sys_role_permission(id, role_id, permission_id)
SELECT 31, 1, 31
FROM DUAL
WHERE NOT EXISTS(SELECT 1 FROM sys_role_permission WHERE id = 31);

INSERT INTO sys_role_permission(id, role_id, permission_id)
SELECT 32, 1, 32
FROM DUAL
WHERE NOT EXISTS(SELECT 1 FROM sys_role_permission WHERE id = 32);

INSERT INTO sys_role_permission(id, role_id, permission_id)
SELECT 33, 1, 33
FROM DUAL
WHERE NOT EXISTS(SELECT 1 FROM sys_role_permission WHERE id = 33);

INSERT INTO sys_role_permission(id, role_id, permission_id)
SELECT 34, 1, 34
FROM DUAL
WHERE NOT EXISTS(SELECT 1 FROM sys_role_permission WHERE id = 34);

INSERT INTO sys_role_permission(id, role_id, permission_id)
SELECT 35, 1, 35
FROM DUAL
WHERE NOT EXISTS(SELECT 1 FROM sys_role_permission WHERE id = 35);

-- ================================================================
-- 8.26 操作审计日志（M6.4 仅审计日志）
-- ================================================================
CREATE TABLE IF NOT EXISTS sys_audit_log
(
    id             BIGINT      NOT NULL AUTO_INCREMENT COMMENT '审计ID',
    operator_id    BIGINT               DEFAULT NULL COMMENT '操作人ID',
    operator_name  VARCHAR(64)          DEFAULT NULL COMMENT '操作人账号',
    module         VARCHAR(64) NOT NULL COMMENT '业务模块',
    action         VARCHAR(64) NOT NULL COMMENT '操作动作',
    target_type    VARCHAR(64)          DEFAULT NULL COMMENT '操作对象类型',
    target_id      VARCHAR(64)          DEFAULT NULL COMMENT '操作对象ID',
    request_method VARCHAR(16)          DEFAULT NULL COMMENT 'HTTP方法',
    request_path   VARCHAR(255)         DEFAULT NULL COMMENT '请求路径',
    source_ip      VARCHAR(64)          DEFAULT NULL COMMENT '来源IP',
    result         VARCHAR(16) NOT NULL COMMENT '结果：SUCCESS/FAILURE',
    error_message  VARCHAR(512)         DEFAULT NULL COMMENT '失败原因',
    duration_ms    INT                  DEFAULT NULL COMMENT '耗时（毫秒）',
    created_at     DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
    PRIMARY KEY (id),
    KEY idx_operator_id (operator_id),
    KEY idx_module_action (module, action),
    KEY idx_created_at (created_at)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='操作审计日志';

-- ================================================================
-- 8.27 定时任务启停开关（M6.5 定时任务 CRUD）
-- ================================================================
SET @enabled_col_exists := (SELECT COUNT(*)
                            FROM information_schema.COLUMNS
                            WHERE TABLE_SCHEMA = DATABASE()
                              AND TABLE_NAME = 'test_task'
                              AND COLUMN_NAME = 'enabled');

SET @ddl := IF(@enabled_col_exists = 0,
               'ALTER TABLE test_task ADD COLUMN enabled TINYINT NOT NULL DEFAULT 1 COMMENT ''是否启用：1-启用、0-停用'' AFTER next_fire_time',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

-- ================================================================
-- 8.28 source_type 字典补充「外部导入」（M6.5 批次 2 用例导入）
-- ================================================================
INSERT INTO sys_dict_data(id, dict_type, dict_label, dict_value, sort_order, css_class)
SELECT 91, 'source_type', '外部导入', 'imported', 4, 'tag-blue'
FROM DUAL
WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE id = 91);

UPDATE sys_dict_type
SET description='用例/元素/链路的来源: auto/manual/hybrid/imported'
WHERE dict_type = 'source_type'
  AND description NOT LIKE '%imported%';

-- ================================================================
-- 8.29 执行节点弹性伸缩配置（M6.5 批次 3 节点弹性伸缩）
-- ================================================================
CREATE TABLE IF NOT EXISTS exec_scaling_config
(
    id            BIGINT NOT NULL COMMENT '配置ID（固定为1）',
    min_instances INT    NOT NULL DEFAULT 1 COMMENT '最小实例数',
    max_instances INT    NOT NULL DEFAULT 5 COMMENT '最大实例数',
    updated_at    DATETIME        DEFAULT NULL COMMENT '更新时间',
    PRIMARY KEY (id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='执行节点弹性伸缩配置';

INSERT INTO exec_scaling_config(id, min_instances, max_instances, updated_at)
SELECT 1, 1, 5, NOW()
FROM DUAL
WHERE NOT EXISTS(SELECT 1 FROM exec_scaling_config WHERE id = 1);

-- ================================================================
-- 8.30 单步调试会话表（M6.5 批次 4 单步调试）
-- ================================================================
CREATE TABLE IF NOT EXISTS debug_session
(
    id                 BIGINT      NOT NULL AUTO_INCREMENT COMMENT '调试会话ID',
    execution_id       BIGINT      NOT NULL COMMENT '来源执行记录ID',
    task_id            BIGINT               DEFAULT NULL COMMENT '任务ID',
    case_id            BIGINT      NOT NULL COMMENT '用例ID',
    case_name          VARCHAR(255)         DEFAULT NULL COMMENT '用例名称',
    node_id            BIGINT      NOT NULL COMMENT '执行节点ID',
    status             VARCHAR(16) NOT NULL COMMENT '状态：CREATED/RUNNING/PAUSED/COMPLETED/STOPPED/FAILED/EXPIRED',
    current_step_order INT                  DEFAULT 0 COMMENT '当前步骤序号',
    total_steps        INT         NOT NULL DEFAULT 0 COMMENT '步骤总数',
    current_screenshot MEDIUMTEXT           DEFAULT NULL COMMENT '当前步骤截图(Base64)',
    last_event_at      DATETIME             DEFAULT NULL COMMENT '最后事件时间',
    expires_at         DATETIME             DEFAULT NULL COMMENT '硬过期时间',
    created_by         BIGINT               DEFAULT NULL COMMENT '创建人',
    created_at         DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at         DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_execution_id (execution_id),
    KEY idx_status_last_event (status, last_event_at)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='单步调试会话';

-- ================================================================
-- 8.31 知识库三表（S7-A 知识库基座）
-- ================================================================
CREATE TABLE IF NOT EXISTS knowledge_base
(
    id          BIGINT       NOT NULL COMMENT '知识库ID',
    base_code   VARCHAR(64)  NOT NULL COMMENT '知识库编码',
    base_name   VARCHAR(128) NOT NULL COMMENT '知识库名称',
    description VARCHAR(512)          DEFAULT NULL COMMENT '知识库描述',
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1-启用、0-禁用',
    is_delete   TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除、1-已删除',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_base_code ((IF(is_delete = 0, base_code, NULL))),
    KEY idx_status (status),
    KEY idx_is_delete (is_delete)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='知识库';

CREATE TABLE IF NOT EXISTS knowledge_document
(
    id               BIGINT       NOT NULL COMMENT '文档ID',
    base_id          BIGINT       NOT NULL COMMENT '知识库ID',
    title            VARCHAR(256) NOT NULL COMMENT '文档标题',
    source_type      VARCHAR(32)  NOT NULL DEFAULT 'manual' COMMENT '来源类型：manual/upload/url/case/defect/doc',
    source_uri       VARCHAR(512)          DEFAULT NULL COMMENT '来源地址',
    content_checksum CHAR(64)     NOT NULL COMMENT '正文SHA-256（十六进制）',
    char_count       INT          NOT NULL DEFAULT 0 COMMENT '正文字符数',
    chunk_count      INT          NOT NULL DEFAULT 0 COMMENT '切片数',
    status           VARCHAR(16)  NOT NULL DEFAULT 'pending' COMMENT '状态：pending/processing/ready/failed',
    embedding_model  VARCHAR(128) NOT NULL DEFAULT '' COMMENT '向量模型名称',
    dim              INT          NOT NULL DEFAULT 0 COMMENT '向量维度',
    error_message    VARCHAR(512)          DEFAULT NULL COMMENT '失败原因',
    is_delete        TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除、1-已删除',
    created_at       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_document_checksum ((IF(is_delete = 0, base_id, NULL)), (IF(is_delete = 0, content_checksum, NULL))),
    KEY idx_base_id (base_id),
    KEY idx_source_type (source_type),
    KEY idx_status (status),
    KEY idx_is_delete (is_delete)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='知识库文档';

CREATE TABLE IF NOT EXISTS knowledge_chunk
(
    id               BIGINT       NOT NULL COMMENT '切片ID',
    doc_id           BIGINT       NOT NULL COMMENT '文档ID',
    base_id          BIGINT       NOT NULL COMMENT '知识库ID（冗余，供候选集过滤）',
    chunk_index      INT          NOT NULL COMMENT '切片序号（从0开始）',
    content          MEDIUMTEXT   NOT NULL COMMENT '切片正文',
    content_checksum CHAR(64)     NOT NULL COMMENT '切片正文SHA-256（十六进制）',
    embedding_model  VARCHAR(128) NOT NULL COMMENT '向量模型名称',
    dim              INT          NOT NULL COMMENT '向量维度',
    embedding        MEDIUMBLOB   NOT NULL COMMENT '向量：小端 float32 原始字节，长度=dim*4',
    is_delete        TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除、1-已删除',
    created_at       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_chunk_index ((IF(is_delete = 0, doc_id, NULL)), (IF(is_delete = 0, chunk_index, NULL))),
    KEY idx_base_id (base_id),
    KEY idx_embedding_model (embedding_model),
    KEY idx_is_delete (is_delete)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='知识库切片';

-- ================================================================
-- 8.32 知识库字典与权限码（S7-A 知识库基座）
-- ================================================================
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

-- ================================================================
-- 8.33 Agent 记忆向量化（S7-D 记忆语义召回）
-- 06 已包含四个向量列与模式值文本化；本段用于存量库补齐，通过 information_schema 判断，可重复执行
-- ================================================================
SET @mem_checksum_exists := (SELECT COUNT(*)
                             FROM information_schema.COLUMNS
                             WHERE TABLE_SCHEMA = DATABASE()
                               AND TABLE_NAME = 'agent_memory'
                               AND COLUMN_NAME = 'content_checksum');

SET @ddl := IF(@mem_checksum_exists = 0,
               'ALTER TABLE agent_memory ADD COLUMN content_checksum CHAR(64) NOT NULL DEFAULT '''' COMMENT ''记忆文本SHA-256（十六进制）'' AFTER hit_count',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

SET @mem_model_exists := (SELECT COUNT(*)
                          FROM information_schema.COLUMNS
                          WHERE TABLE_SCHEMA = DATABASE()
                            AND TABLE_NAME = 'agent_memory'
                            AND COLUMN_NAME = 'embedding_model');

SET @ddl := IF(@mem_model_exists = 0,
               'ALTER TABLE agent_memory ADD COLUMN embedding_model VARCHAR(128) NOT NULL DEFAULT '''' COMMENT ''向量模型名称'' AFTER content_checksum',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

SET @mem_dim_exists := (SELECT COUNT(*)
                        FROM information_schema.COLUMNS
                        WHERE TABLE_SCHEMA = DATABASE()
                          AND TABLE_NAME = 'agent_memory'
                          AND COLUMN_NAME = 'dim');

SET @ddl := IF(@mem_dim_exists = 0,
               'ALTER TABLE agent_memory ADD COLUMN dim INT NOT NULL DEFAULT 0 COMMENT ''向量维度'' AFTER embedding_model',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

SET @mem_embedding_exists := (SELECT COUNT(*)
                              FROM information_schema.COLUMNS
                              WHERE TABLE_SCHEMA = DATABASE()
                                AND TABLE_NAME = 'agent_memory'
                                AND COLUMN_NAME = 'embedding');

SET @ddl := IF(@mem_embedding_exists = 0,
               'ALTER TABLE agent_memory ADD COLUMN embedding MEDIUMBLOB NULL COMMENT ''向量：小端 float32 原始字节，长度=dim*4'' AFTER dim',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

SET @mem_value_type := (SELECT DATA_TYPE
                        FROM information_schema.COLUMNS
                        WHERE TABLE_SCHEMA = DATABASE()
                          AND TABLE_NAME = 'agent_memory'
                          AND COLUMN_NAME = 'pattern_value');

SET @ddl := IF(@mem_value_type IS NOT NULL AND @mem_value_type <> 'mediumtext',
               'ALTER TABLE agent_memory MODIFY COLUMN pattern_value MEDIUMTEXT NULL COMMENT ''模式值（自由文本，供语义召回）''',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

SET @mem_embedding_idx := (SELECT COUNT(*)
                           FROM information_schema.STATISTICS
                           WHERE TABLE_SCHEMA = DATABASE()
                             AND TABLE_NAME = 'agent_memory'
                             AND INDEX_NAME = 'idx_embedding_model');

SET @ddl := IF(@mem_embedding_idx = 0, 'ALTER TABLE agent_memory ADD KEY idx_embedding_model (embedding_model)',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;
