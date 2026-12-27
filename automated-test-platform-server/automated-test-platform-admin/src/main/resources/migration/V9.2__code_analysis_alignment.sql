-- Flyway V9.2：代码分析域存量结构对齐

-- 2.1 change_analysis：变更规模与风险评分落库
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

-- 2.2 change_analysis：AI 摘要补齐状态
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

-- 2.3 change_analysis：diff 补丁持久化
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

-- 2.4 affected_scope：影响类型与影响依据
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

-- 2.5 affected_scope：文件变更类型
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

-- 2.6 变更分析状态枚举对齐与 analysis_status 字典补序
ALTER TABLE change_analysis
    MODIFY COLUMN status VARCHAR(16) NOT NULL DEFAULT 'pending' COMMENT '状态：pending/running/completed/failed';
UPDATE sys_dict_data
SET sort_order=2
WHERE id = 10
  AND dict_type = 'analysis_status';
UPDATE sys_dict_data
SET sort_order=3
WHERE id = 11
  AND dict_type = 'analysis_status';
UPDATE sys_dict_data
SET sort_order=4
WHERE id = 12
  AND dict_type = 'analysis_status';
INSERT IGNORE INTO sys_dict_data(id, dict_type, dict_label, dict_value, sort_order, css_class)
VALUES (102, 'analysis_status', '待执行', 'pending', 1, 'tag-gray');

-- 2.7 变更分析权限码
INSERT IGNORE INTO sys_permission(id, permission_code, permission_name, resource_type, parent_id, sort_order, status)
VALUES (40, 'test:analysis', '变更分析', 'menu', NULL, 13, 1),
       (41, 'test:analysis:read', '变更分析查看', 'api', 40, 1, 1),
       (42, 'test:analysis:write', '变更分析维护', 'api', 40, 2, 1);
INSERT IGNORE INTO sys_role_permission(id, role_id, permission_id)
VALUES (40, 1, 40),
       (41, 1, 41),
       (42, 1, 42);

-- 2.8 变更分析失败原因与 AI 用例生成状态
SET @analysis_failure_col_exists := (SELECT COUNT(*)
                                     FROM information_schema.COLUMNS
                                     WHERE TABLE_SCHEMA = DATABASE()
                                       AND TABLE_NAME = 'change_analysis'
                                       AND COLUMN_NAME = 'failure_reason');
SET @ddl := IF(@analysis_failure_col_exists = 0,
               'ALTER TABLE change_analysis ADD COLUMN failure_reason VARCHAR(512) DEFAULT NULL COMMENT ''失败原因，仅在 status=failed 时有值'' AFTER manual_description',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
SET @analysis_gen_status_col_exists := (SELECT COUNT(*)
                                        FROM information_schema.COLUMNS
                                        WHERE TABLE_SCHEMA = DATABASE()
                                          AND TABLE_NAME = 'change_analysis'
                                          AND COLUMN_NAME = 'case_generation_status');
SET @ddl := IF(@analysis_gen_status_col_exists = 0,
               'ALTER TABLE change_analysis ADD COLUMN case_generation_status VARCHAR(16) NOT NULL DEFAULT ''pending'' COMMENT ''AI用例生成状态：pending/generating/generated/skipped/failed'' AFTER failure_reason',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 2.9 change_analysis：AI 摘要来源
SET @analysis_summary_source_col_exists := (SELECT COUNT(*)
                                            FROM information_schema.COLUMNS
                                            WHERE TABLE_SCHEMA = DATABASE()
                                              AND TABLE_NAME = 'change_analysis'
                                              AND COLUMN_NAME = 'ai_summary_source');
SET @ddl := IF(@analysis_summary_source_col_exists = 0,
               'ALTER TABLE change_analysis ADD COLUMN ai_summary_source VARCHAR(16) DEFAULT NULL COMMENT ''AI摘要来源：llm-真实模型、heuristic-服务内启发式，NULL 表示历史数据未记录'' AFTER ai_summary_error',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 2.10 change_analysis：AI 用例生成失败或部分失败原因
-- 记录自动生成用例全部失败或部分失败的摘要原因，便于页面查看与告警排查；
-- 按列存在性判断，可重复执行。
SET @analysis_gen_error_col_exists := (SELECT COUNT(*)
                                       FROM information_schema.COLUMNS
                                       WHERE TABLE_SCHEMA = DATABASE()
                                         AND TABLE_NAME = 'change_analysis'
                                         AND COLUMN_NAME = 'case_generation_error');
SET @ddl := IF(@analysis_gen_error_col_exists = 0,
               'ALTER TABLE change_analysis ADD COLUMN case_generation_error VARCHAR(512) DEFAULT NULL COMMENT ''AI用例生成失败或部分失败原因'' AFTER case_generation_status',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 2.11 affected_scope：影响范围圈选人工增删与覆盖
SET @as_selection_source_col_exists := (SELECT COUNT(*)
                                        FROM information_schema.COLUMNS
                                        WHERE TABLE_SCHEMA = DATABASE()
                                          AND TABLE_NAME = 'affected_scope'
                                          AND COLUMN_NAME = 'selection_source');
SET @ddl := IF(@as_selection_source_col_exists = 0,
               'ALTER TABLE affected_scope ADD COLUMN selection_source VARCHAR(16) NOT NULL DEFAULT ''auto'' COMMENT ''条目来源：auto-自动分析、manual-人工新增或覆盖'' AFTER selected_for_regression, ADD COLUMN auto_selected_for_regression TINYINT DEFAULT NULL COMMENT ''自动基线快照，支持恢复自动；人工新增行为 NULL'' AFTER selection_source, ADD COLUMN manual_reason VARCHAR(512) DEFAULT NULL COMMENT ''人工调整/新增原因'' AFTER auto_selected_for_regression, ADD COLUMN manual_user_id BIGINT DEFAULT NULL COMMENT ''最后人工操作人 ID'' AFTER manual_reason, ADD COLUMN manual_adjusted_at DATETIME DEFAULT NULL COMMENT ''最后人工操作时间'' AFTER manual_user_id',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
UPDATE affected_scope
SET auto_selected_for_regression=selected_for_regression
WHERE auto_selected_for_regression IS NULL
  AND selection_source = 'auto';

-- 2.12 affected_scope / change_analysis：关联文件与变更文件列表
-- affected_scope 记录引擎返回的关联文件，change_analysis 记录本次变更文件列表
-- affected_scope：影响范围关联文件列表
SET @as_related_files_col_exists := (SELECT COUNT(*)
                                     FROM information_schema.COLUMNS
                                     WHERE TABLE_SCHEMA = DATABASE()
                                       AND TABLE_NAME = 'affected_scope'
                                       AND COLUMN_NAME = 'related_files');
SET @ddl := IF(@as_related_files_col_exists = 0,
               'ALTER TABLE affected_scope ADD COLUMN related_files JSON DEFAULT NULL COMMENT ''关联文件路径列表 JSON，引擎未返回时为空'' AFTER manual_adjusted_at',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
-- change_analysis：本次变更文件列表
SET @ca_changed_file_list_col_exists := (SELECT COUNT(*)
                                         FROM information_schema.COLUMNS
                                         WHERE TABLE_SCHEMA = DATABASE()
                                           AND TABLE_NAME = 'change_analysis'
                                           AND COLUMN_NAME = 'changed_file_list');
SET @ddl := IF(@ca_changed_file_list_col_exists = 0,
               'ALTER TABLE change_analysis ADD COLUMN changed_file_list JSON DEFAULT NULL COMMENT ''变更文件路径列表 JSON，供 AI 与影响关系图使用'' AFTER diff_patch_truncated',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 2.13 目标系统登录配置字典：test_login_config / test_user
-- 变更分析自动生成用例需要登录目标系统：登录接口、请求参数、令牌提取与前端令牌存储键由字典
-- test_login_config 配置，测试账号由字典 test_user 配置（仅测试环境使用，字典值按 JSON 原文明文保存）；
-- dict_value 扩容到 512 以容纳 JSON 配置，MODIFY 幂等。
ALTER TABLE sys_dict_data
    MODIFY COLUMN dict_value VARCHAR(512) NOT NULL COMMENT '字典值（实际值，JSON 配置按原文保存）';
-- 字典类型：test_login_config、test_user
INSERT IGNORE INTO sys_dict_type(id, dict_type, dict_name, description)
VALUES (27, 'test_login_config', '测试系统登录配置',
        '目标系统登录接口路径、请求参数格式、令牌提取与前端令牌存储键（JSON）'),
       (28, 'test_user', '测试账号', '目标系统测试账号与明文密码（JSON 格式）');
-- 字典数据：
-- 163 test_login_config 人员报工系统登录接口；
-- 164 test_user 管理员测试账号（测试账号与明文密码以字典 JSON 为准）
INSERT IGNORE INTO sys_dict_data(id, dict_type, dict_label, dict_value, sort_order, css_class, description)
VALUES (163, 'test_login_config', '报工系统登录接口',
        '{"loginPath":"/api/login","method":"POST","contentType":"application/json","requestFields":{"email":"{username}","employeeId":"{username}","password":"{password}"},"tokenHeader":"Authorization","tokenPrefix":"Bearer ","tokenJsonPath":"token","frontendTokenStorageKey":"token"}',
        1, NULL, '人员报工系统登录接口路径、请求参数模板与令牌提取配置'),
       (164, 'test_user', '管理员测试账号',
        '{"username":"4611210088","password":"sgepri.6186","role":"ROLE_ADMIN","displayName":"系统管理员"}', 1, NULL,
        '人员报工系统默认管理员测试账号（测试环境明文保存）');

-- 2.14 git_commit：uk_repo_hash → uk_active_repo_hash（活动行唯一键）
-- 提交记录按 (repo_id, commit_hash) 撞键后回查复用依赖本唯一键保持等价冲突语义。
DROP TEMPORARY TABLE IF EXISTS tmp_git_commit_dup;
CREATE TEMPORARY TABLE tmp_git_commit_dup AS
SELECT id
FROM (SELECT id, ROW_NUMBER() OVER (PARTITION BY repo_id,commit_hash ORDER BY id) AS rn
      FROM git_commit
      WHERE is_delete = 0) ranked
WHERE ranked.rn > 1;
UPDATE git_commit t JOIN tmp_git_commit_dup d ON t.id = d.id
SET t.is_delete=1,
    t.updated_at= CURRENT_TIMESTAMP;
DROP TEMPORARY TABLE IF EXISTS tmp_git_commit_dup;
SET @commit_old_key_exists := (SELECT COUNT(*)
                               FROM information_schema.STATISTICS
                               WHERE TABLE_SCHEMA = DATABASE()
                                 AND TABLE_NAME = 'git_commit'
                                 AND INDEX_NAME = 'uk_repo_hash');
SET @ddl := IF(@commit_old_key_exists > 0, 'ALTER TABLE git_commit DROP INDEX uk_repo_hash', 'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
SET @commit_plain_idx_exists := (SELECT COUNT(*)
                                 FROM information_schema.STATISTICS
                                 WHERE TABLE_SCHEMA = DATABASE()
                                   AND TABLE_NAME = 'git_commit'
                                   AND INDEX_NAME = 'idx_repo_hash');
SET @ddl := IF(@commit_plain_idx_exists = 0, 'ALTER TABLE git_commit ADD KEY idx_repo_hash (repo_id, commit_hash)',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
SET @commit_key_col_exists := (SELECT COUNT(*)
                               FROM information_schema.COLUMNS
                               WHERE TABLE_SCHEMA = DATABASE()
                                 AND TABLE_NAME = 'git_commit'
                                 AND COLUMN_NAME = 'active_repo_hash');
SET @ddl := IF(@commit_key_col_exists = 0,
               'ALTER TABLE git_commit ADD COLUMN active_repo_hash VARCHAR(64) GENERATED ALWAYS AS (CASE WHEN is_delete=0 THEN CONCAT(repo_id, '':'', commit_hash) ELSE NULL END) STORED COMMENT ''活动行唯一键：仓库ID+提交哈希，逻辑删除后为NULL''',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
SET @commit_key_idx_exists := (SELECT COUNT(*)
                               FROM information_schema.STATISTICS
                               WHERE TABLE_SCHEMA = DATABASE()
                                 AND TABLE_NAME = 'git_commit'
                                 AND INDEX_NAME = 'uk_active_repo_hash');
SET @ddl :=
        IF(@commit_key_idx_exists = 0, 'ALTER TABLE git_commit ADD UNIQUE KEY uk_active_repo_hash (active_repo_hash)',
           'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
