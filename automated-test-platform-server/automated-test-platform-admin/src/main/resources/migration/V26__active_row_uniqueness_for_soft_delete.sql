-- 软删后同名资源撞唯一键修复：为逻辑删除表补活动行唯一键（TD-328，对应升级脚本 8.53）
-- 方案与 V13 一致：先生成列收敛活动行键，逻辑删除后置 NULL；原不含 is_delete 的唯一键降级为普通索引
-- 可重复执行：删除键、新增列与新增索引均按 information_schema 存在性判断

-- ================================================================
-- sys_user：uk_username → 活动行唯一键 uk_active_username
-- ================================================================
DROP
    TEMPORARY TABLE IF EXISTS tmp_sys_user_dup;

CREATE
    TEMPORARY TABLE tmp_sys_user_dup AS
SELECT id
FROM (SELECT id,
             ROW_NUMBER() OVER (PARTITION BY username ORDER BY id) AS rn
      FROM sys_user
      WHERE is_delete = 0) ranked
WHERE ranked.rn > 1;

UPDATE sys_user t JOIN tmp_sys_user_dup d
    ON t.id = d.id
SET t.is_delete=1,
    t.updated_at= CURRENT_TIMESTAMP;

DROP
    TEMPORARY TABLE IF EXISTS tmp_sys_user_dup;

SET
    @user_old_key_exists := (SELECT COUNT(*)
                             FROM information_schema.STATISTICS
                             WHERE TABLE_SCHEMA = DATABASE()
                               AND TABLE_NAME = 'sys_user'
                               AND INDEX_NAME = 'uk_username');

SET
    @ddl := IF(@user_old_key_exists > 0, 'ALTER TABLE sys_user DROP INDEX uk_username', 'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

SET
    @user_plain_idx_exists := (SELECT COUNT(*)
                               FROM information_schema.STATISTICS
                               WHERE TABLE_SCHEMA = DATABASE()
                                 AND TABLE_NAME = 'sys_user'
                                 AND INDEX_NAME = 'idx_username');

SET
    @ddl := IF(@user_plain_idx_exists = 0, 'ALTER TABLE sys_user ADD KEY idx_username (username)', 'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

SET
    @user_key_col_exists := (SELECT COUNT(*)
                             FROM information_schema.COLUMNS
                             WHERE TABLE_SCHEMA = DATABASE()
                               AND TABLE_NAME = 'sys_user'
                               AND COLUMN_NAME = 'active_username');

SET
    @ddl := IF(@user_key_col_exists = 0,
               'ALTER TABLE sys_user ADD COLUMN active_username VARCHAR(64) GENERATED ALWAYS AS (CASE WHEN is_delete=0 THEN username ELSE NULL END) STORED COMMENT ''活动行唯一键：用户名，逻辑删除后为NULL''',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

SET
    @user_key_idx_exists := (SELECT COUNT(*)
                             FROM information_schema.STATISTICS
                             WHERE TABLE_SCHEMA = DATABASE()
                               AND TABLE_NAME = 'sys_user'
                               AND INDEX_NAME = 'uk_active_username');

SET
    @ddl := IF(@user_key_idx_exists = 0, 'ALTER TABLE sys_user ADD UNIQUE KEY uk_active_username (active_username)',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

-- ================================================================
-- sys_role：uk_role_code → 活动行唯一键 uk_active_role_code
-- ================================================================
DROP
    TEMPORARY TABLE IF EXISTS tmp_sys_role_dup;

CREATE
    TEMPORARY TABLE tmp_sys_role_dup AS
SELECT id
FROM (SELECT id,
             ROW_NUMBER() OVER (PARTITION BY role_code ORDER BY id) AS rn
      FROM sys_role
      WHERE is_delete = 0) ranked
WHERE ranked.rn > 1;

UPDATE sys_role t JOIN tmp_sys_role_dup d
    ON t.id = d.id
SET t.is_delete=1,
    t.updated_at= CURRENT_TIMESTAMP;

DROP
    TEMPORARY TABLE IF EXISTS tmp_sys_role_dup;

SET
    @role_old_key_exists := (SELECT COUNT(*)
                             FROM information_schema.STATISTICS
                             WHERE TABLE_SCHEMA = DATABASE()
                               AND TABLE_NAME = 'sys_role'
                               AND INDEX_NAME = 'uk_role_code');

SET
    @ddl := IF(@role_old_key_exists > 0, 'ALTER TABLE sys_role DROP INDEX uk_role_code', 'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

SET
    @role_plain_idx_exists := (SELECT COUNT(*)
                               FROM information_schema.STATISTICS
                               WHERE TABLE_SCHEMA = DATABASE()
                                 AND TABLE_NAME = 'sys_role'
                                 AND INDEX_NAME = 'idx_role_code');

SET
    @ddl := IF(@role_plain_idx_exists = 0, 'ALTER TABLE sys_role ADD KEY idx_role_code (role_code)', 'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

SET
    @role_key_col_exists := (SELECT COUNT(*)
                             FROM information_schema.COLUMNS
                             WHERE TABLE_SCHEMA = DATABASE()
                               AND TABLE_NAME = 'sys_role'
                               AND COLUMN_NAME = 'active_role_code');

SET
    @ddl := IF(@role_key_col_exists = 0,
               'ALTER TABLE sys_role ADD COLUMN active_role_code VARCHAR(64) GENERATED ALWAYS AS (CASE WHEN is_delete=0 THEN role_code ELSE NULL END) STORED COMMENT ''活动行唯一键：角色编码，逻辑删除后为NULL''',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

SET
    @role_key_idx_exists := (SELECT COUNT(*)
                             FROM information_schema.STATISTICS
                             WHERE TABLE_SCHEMA = DATABASE()
                               AND TABLE_NAME = 'sys_role'
                               AND INDEX_NAME = 'uk_active_role_code');

SET
    @ddl := IF(@role_key_idx_exists = 0, 'ALTER TABLE sys_role ADD UNIQUE KEY uk_active_role_code (active_role_code)',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

-- ================================================================
-- sys_permission：uk_permission_code → 活动行唯一键 uk_active_permission_code
-- ================================================================
DROP
    TEMPORARY TABLE IF EXISTS tmp_sys_permission_dup;

CREATE
    TEMPORARY TABLE tmp_sys_permission_dup AS
SELECT id
FROM (SELECT id,
             ROW_NUMBER() OVER (PARTITION BY permission_code ORDER BY id) AS rn
      FROM sys_permission
      WHERE is_delete = 0) ranked
WHERE ranked.rn > 1;

UPDATE sys_permission t JOIN tmp_sys_permission_dup d
    ON t.id = d.id
SET t.is_delete=1,
    t.updated_at= CURRENT_TIMESTAMP;

DROP
    TEMPORARY TABLE IF EXISTS tmp_sys_permission_dup;

SET
    @perm_old_key_exists := (SELECT COUNT(*)
                             FROM information_schema.STATISTICS
                             WHERE TABLE_SCHEMA = DATABASE()
                               AND TABLE_NAME = 'sys_permission'
                               AND INDEX_NAME = 'uk_permission_code');

SET
    @ddl := IF(@perm_old_key_exists > 0, 'ALTER TABLE sys_permission DROP INDEX uk_permission_code', 'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

SET
    @perm_plain_idx_exists := (SELECT COUNT(*)
                               FROM information_schema.STATISTICS
                               WHERE TABLE_SCHEMA = DATABASE()
                                 AND TABLE_NAME = 'sys_permission'
                                 AND INDEX_NAME = 'idx_permission_code');

SET
    @ddl := IF(@perm_plain_idx_exists = 0, 'ALTER TABLE sys_permission ADD KEY idx_permission_code (permission_code)',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

SET
    @perm_key_col_exists := (SELECT COUNT(*)
                             FROM information_schema.COLUMNS
                             WHERE TABLE_SCHEMA = DATABASE()
                               AND TABLE_NAME = 'sys_permission'
                               AND COLUMN_NAME = 'active_permission_code');

SET
    @ddl := IF(@perm_key_col_exists = 0,
               'ALTER TABLE sys_permission ADD COLUMN active_permission_code VARCHAR(128) GENERATED ALWAYS AS (CASE WHEN is_delete=0 THEN permission_code ELSE NULL END) STORED COMMENT ''活动行唯一键：权限编码，逻辑删除后为NULL''',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

SET
    @perm_key_idx_exists := (SELECT COUNT(*)
                             FROM information_schema.STATISTICS
                             WHERE TABLE_SCHEMA = DATABASE()
                               AND TABLE_NAME = 'sys_permission'
                               AND INDEX_NAME = 'uk_active_permission_code');

SET
    @ddl := IF(@perm_key_idx_exists = 0,
               'ALTER TABLE sys_permission ADD UNIQUE KEY uk_active_permission_code (active_permission_code)',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

-- ================================================================
-- sys_environment：uk_env_code → 活动行唯一键 uk_active_env_code
-- ================================================================
DROP
    TEMPORARY TABLE IF EXISTS tmp_sys_environment_dup;

CREATE
    TEMPORARY TABLE tmp_sys_environment_dup AS
SELECT id
FROM (SELECT id,
             ROW_NUMBER() OVER (PARTITION BY env_code ORDER BY id) AS rn
      FROM sys_environment
      WHERE is_delete = 0) ranked
WHERE ranked.rn > 1;

UPDATE sys_environment t JOIN tmp_sys_environment_dup d
    ON t.id = d.id
SET t.is_delete=1,
    t.updated_at= CURRENT_TIMESTAMP;

DROP
    TEMPORARY TABLE IF EXISTS tmp_sys_environment_dup;

SET
    @env_old_key_exists := (SELECT COUNT(*)
                            FROM information_schema.STATISTICS
                            WHERE TABLE_SCHEMA = DATABASE()
                              AND TABLE_NAME = 'sys_environment'
                              AND INDEX_NAME = 'uk_env_code');

SET
    @ddl := IF(@env_old_key_exists > 0, 'ALTER TABLE sys_environment DROP INDEX uk_env_code', 'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

SET
    @env_plain_idx_exists := (SELECT COUNT(*)
                              FROM information_schema.STATISTICS
                              WHERE TABLE_SCHEMA = DATABASE()
                                AND TABLE_NAME = 'sys_environment'
                                AND INDEX_NAME = 'idx_env_code');

SET
    @ddl := IF(@env_plain_idx_exists = 0, 'ALTER TABLE sys_environment ADD KEY idx_env_code (env_code)', 'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

SET
    @env_key_col_exists := (SELECT COUNT(*)
                            FROM information_schema.COLUMNS
                            WHERE TABLE_SCHEMA = DATABASE()
                              AND TABLE_NAME = 'sys_environment'
                              AND COLUMN_NAME = 'active_env_code');

SET
    @ddl := IF(@env_key_col_exists = 0,
               'ALTER TABLE sys_environment ADD COLUMN active_env_code VARCHAR(64) GENERATED ALWAYS AS (CASE WHEN is_delete=0 THEN env_code ELSE NULL END) STORED COMMENT ''活动行唯一键：环境编码，逻辑删除后为NULL''',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

SET
    @env_key_idx_exists := (SELECT COUNT(*)
                            FROM information_schema.STATISTICS
                            WHERE TABLE_SCHEMA = DATABASE()
                              AND TABLE_NAME = 'sys_environment'
                              AND INDEX_NAME = 'uk_active_env_code');

SET
    @ddl := IF(@env_key_idx_exists = 0,
               'ALTER TABLE sys_environment ADD UNIQUE KEY uk_active_env_code (active_env_code)', 'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

-- ================================================================
-- sys_dict_type：uk_dict_type → 活动行唯一键 uk_active_dict_type
-- ================================================================
DROP
    TEMPORARY TABLE IF EXISTS tmp_sys_dict_type_dup;

CREATE
    TEMPORARY TABLE tmp_sys_dict_type_dup AS
SELECT id
FROM (SELECT id,
             ROW_NUMBER() OVER (PARTITION BY dict_type ORDER BY id) AS rn
      FROM sys_dict_type
      WHERE is_delete = 0) ranked
WHERE ranked.rn > 1;

UPDATE sys_dict_type t JOIN tmp_sys_dict_type_dup d
    ON t.id = d.id
SET t.is_delete=1,
    t.updated_at= CURRENT_TIMESTAMP;

DROP
    TEMPORARY TABLE IF EXISTS tmp_sys_dict_type_dup;

SET
    @dict_type_old_key_exists := (SELECT COUNT(*)
                                  FROM information_schema.STATISTICS
                                  WHERE TABLE_SCHEMA = DATABASE()
                                    AND TABLE_NAME = 'sys_dict_type'
                                    AND INDEX_NAME = 'uk_dict_type');

SET
    @ddl := IF(@dict_type_old_key_exists > 0, 'ALTER TABLE sys_dict_type DROP INDEX uk_dict_type', 'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

SET
    @dict_type_plain_idx_exists := (SELECT COUNT(*)
                                    FROM information_schema.STATISTICS
                                    WHERE TABLE_SCHEMA = DATABASE()
                                      AND TABLE_NAME = 'sys_dict_type'
                                      AND INDEX_NAME = 'idx_dict_type');

SET
    @ddl := IF(@dict_type_plain_idx_exists = 0, 'ALTER TABLE sys_dict_type ADD KEY idx_dict_type (dict_type)',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

SET
    @dict_type_key_col_exists := (SELECT COUNT(*)
                                  FROM information_schema.COLUMNS
                                  WHERE TABLE_SCHEMA = DATABASE()
                                    AND TABLE_NAME = 'sys_dict_type'
                                    AND COLUMN_NAME = 'active_dict_type');

SET
    @ddl := IF(@dict_type_key_col_exists = 0,
               'ALTER TABLE sys_dict_type ADD COLUMN active_dict_type VARCHAR(64) GENERATED ALWAYS AS (CASE WHEN is_delete=0 THEN dict_type ELSE NULL END) STORED COMMENT ''活动行唯一键：字典类型编码，逻辑删除后为NULL''',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

SET
    @dict_type_key_idx_exists := (SELECT COUNT(*)
                                  FROM information_schema.STATISTICS
                                  WHERE TABLE_SCHEMA = DATABASE()
                                    AND TABLE_NAME = 'sys_dict_type'
                                    AND INDEX_NAME = 'uk_active_dict_type');

SET
    @ddl := IF(@dict_type_key_idx_exists = 0,
               'ALTER TABLE sys_dict_type ADD UNIQUE KEY uk_active_dict_type (active_dict_type)', 'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

-- ================================================================
-- sys_dict_data：uk_type_value → 活动行唯一键 uk_active_type_value
-- ================================================================
DROP
    TEMPORARY TABLE IF EXISTS tmp_sys_dict_data_dup;

CREATE
    TEMPORARY TABLE tmp_sys_dict_data_dup AS
SELECT id
FROM (SELECT id,
             ROW_NUMBER() OVER (PARTITION BY dict_type,dict_value ORDER BY id) AS rn
      FROM sys_dict_data
      WHERE is_delete = 0) ranked
WHERE ranked.rn > 1;

UPDATE sys_dict_data t JOIN tmp_sys_dict_data_dup d
    ON t.id = d.id
SET t.is_delete=1,
    t.updated_at= CURRENT_TIMESTAMP;

DROP
    TEMPORARY TABLE IF EXISTS tmp_sys_dict_data_dup;

SET
    @dict_data_old_key_exists := (SELECT COUNT(*)
                                  FROM information_schema.STATISTICS
                                  WHERE TABLE_SCHEMA = DATABASE()
                                    AND TABLE_NAME = 'sys_dict_data'
                                    AND INDEX_NAME = 'uk_type_value');

SET
    @ddl := IF(@dict_data_old_key_exists > 0, 'ALTER TABLE sys_dict_data DROP INDEX uk_type_value', 'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

SET
    @dict_data_plain_idx_exists := (SELECT COUNT(*)
                                    FROM information_schema.STATISTICS
                                    WHERE TABLE_SCHEMA = DATABASE()
                                      AND TABLE_NAME = 'sys_dict_data'
                                      AND INDEX_NAME = 'idx_dict_type_value');

SET
    @ddl := IF(@dict_data_plain_idx_exists = 0,
               'ALTER TABLE sys_dict_data ADD KEY idx_dict_type_value (dict_type, dict_value)', 'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

SET
    @dict_data_key_col_exists := (SELECT COUNT(*)
                                  FROM information_schema.COLUMNS
                                  WHERE TABLE_SCHEMA = DATABASE()
                                    AND TABLE_NAME = 'sys_dict_data'
                                    AND COLUMN_NAME = 'active_type_value');

SET
    @ddl := IF(@dict_data_key_col_exists = 0,
               'ALTER TABLE sys_dict_data ADD COLUMN active_type_value VARCHAR(193) GENERATED ALWAYS AS (CASE WHEN is_delete=0 THEN CONCAT(dict_type, '':'', dict_value) ELSE NULL END) STORED COMMENT ''活动行唯一键：字典类型+字典值，逻辑删除后为NULL''',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

SET
    @dict_data_key_idx_exists := (SELECT COUNT(*)
                                  FROM information_schema.STATISTICS
                                  WHERE TABLE_SCHEMA = DATABASE()
                                    AND TABLE_NAME = 'sys_dict_data'
                                    AND INDEX_NAME = 'uk_active_type_value');

SET
    @ddl := IF(@dict_data_key_idx_exists = 0,
               'ALTER TABLE sys_dict_data ADD UNIQUE KEY uk_active_type_value (active_type_value)', 'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

-- ================================================================
-- git_commit：uk_repo_hash → 活动行唯一键 uk_active_repo_hash
-- 提交记录按 (repo_id, commit_hash) 撞键后回查复用的逻辑（TD-332）依赖本唯一键保持等价冲突语义
-- ================================================================
DROP
    TEMPORARY TABLE IF EXISTS tmp_git_commit_dup;

CREATE
    TEMPORARY TABLE tmp_git_commit_dup AS
SELECT id
FROM (SELECT id,
             ROW_NUMBER() OVER (PARTITION BY repo_id,commit_hash ORDER BY id) AS rn
      FROM git_commit
      WHERE is_delete = 0) ranked
WHERE ranked.rn > 1;

UPDATE git_commit t JOIN tmp_git_commit_dup d
    ON t.id = d.id
SET t.is_delete=1,
    t.updated_at= CURRENT_TIMESTAMP;

DROP
    TEMPORARY TABLE IF EXISTS tmp_git_commit_dup;

SET
    @commit_old_key_exists := (SELECT COUNT(*)
                               FROM information_schema.STATISTICS
                               WHERE TABLE_SCHEMA = DATABASE()
                                 AND TABLE_NAME = 'git_commit'
                                 AND INDEX_NAME = 'uk_repo_hash');

SET
    @ddl := IF(@commit_old_key_exists > 0, 'ALTER TABLE git_commit DROP INDEX uk_repo_hash', 'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

SET
    @commit_plain_idx_exists := (SELECT COUNT(*)
                                 FROM information_schema.STATISTICS
                                 WHERE TABLE_SCHEMA = DATABASE()
                                   AND TABLE_NAME = 'git_commit'
                                   AND INDEX_NAME = 'idx_repo_hash');

SET
    @ddl := IF(@commit_plain_idx_exists = 0, 'ALTER TABLE git_commit ADD KEY idx_repo_hash (repo_id, commit_hash)',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

SET
    @commit_key_col_exists := (SELECT COUNT(*)
                               FROM information_schema.COLUMNS
                               WHERE TABLE_SCHEMA = DATABASE()
                                 AND TABLE_NAME = 'git_commit'
                                 AND COLUMN_NAME = 'active_repo_hash');

SET
    @ddl := IF(@commit_key_col_exists = 0,
               'ALTER TABLE git_commit ADD COLUMN active_repo_hash VARCHAR(64) GENERATED ALWAYS AS (CASE WHEN is_delete=0 THEN CONCAT(repo_id, '':'', commit_hash) ELSE NULL END) STORED COMMENT ''活动行唯一键：仓库ID+提交哈希，逻辑删除后为NULL''',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

SET
    @commit_key_idx_exists := (SELECT COUNT(*)
                               FROM information_schema.STATISTICS
                               WHERE TABLE_SCHEMA = DATABASE()
                                 AND TABLE_NAME = 'git_commit'
                                 AND INDEX_NAME = 'uk_active_repo_hash');

SET
    @ddl := IF(@commit_key_idx_exists = 0,
               'ALTER TABLE git_commit ADD UNIQUE KEY uk_active_repo_hash (active_repo_hash)', 'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;
