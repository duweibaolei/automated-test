-- Flyway V9.1：系统管理域存量结构对齐

-- 1.1 操作审计日志建表
CREATE TABLE IF NOT EXISTS `sys_audit_log`
(
    `id`             bigint      NOT NULL AUTO_INCREMENT COMMENT '审计ID',
    `operator_id`    bigint               DEFAULT NULL COMMENT '操作人ID',
    `operator_name`  varchar(64)          DEFAULT NULL COMMENT '操作人账号',
    `module`         varchar(64) NOT NULL COMMENT '业务模块',
    `action`         varchar(64) NOT NULL COMMENT '操作动作',
    `target_type`    varchar(64)          DEFAULT NULL COMMENT '操作对象类型',
    `target_id`      varchar(64)          DEFAULT NULL COMMENT '操作对象ID',
    `request_method` varchar(16)          DEFAULT NULL COMMENT 'HTTP方法',
    `request_path`   varchar(255)         DEFAULT NULL COMMENT '请求路径',
    `source_ip`      varchar(64)          DEFAULT NULL COMMENT '来源IP',
    `result`         varchar(16) NOT NULL COMMENT '结果：SUCCESS/FAILURE',
    `status`         tinyint     NOT NULL DEFAULT '1' COMMENT '状态：1-启用、0-禁用',
    `error_message`  varchar(512)         DEFAULT NULL COMMENT '失败原因',
    `duration_ms`    int                  DEFAULT NULL COMMENT '耗时（毫秒）',
    `created_at`     datetime    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
    `updated_at`     datetime    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_operator_id` (`operator_id`),
    KEY `idx_module_action` (`module`, `action`),
    KEY `idx_created_at` (`created_at`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='操作审计日志';

-- 1.2 操作审计日志补充公共字段：状态与更新时间
-- 补齐审计日志缺失的 status、updated_at 字段，按列存在性判断，可重复执行。
SET @status_col_exists := (SELECT COUNT(*)
                           FROM information_schema.COLUMNS
                           WHERE TABLE_SCHEMA = DATABASE()
                             AND TABLE_NAME = 'sys_audit_log'
                             AND COLUMN_NAME = 'status');
SET @ddl := IF(@status_col_exists = 0,
               'ALTER TABLE sys_audit_log ADD COLUMN status TINYINT NOT NULL DEFAULT 1 COMMENT ''状态：1-启用、0-禁用'' AFTER result',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
SET @updated_at_col_exists := (SELECT COUNT(*)
                               FROM information_schema.COLUMNS
                               WHERE TABLE_SCHEMA = DATABASE()
                                 AND TABLE_NAME = 'sys_audit_log'
                                 AND COLUMN_NAME = 'updated_at');
SET @ddl := IF(@updated_at_col_exists = 0,
               'ALTER TABLE sys_audit_log ADD COLUMN updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT ''更新时间'' AFTER created_at',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 1.3 操作审计日志读取权限码
-- 审计日志包含操作人、客户端 IP、请求路径与失败原因，需独立读取权限；
-- 补 system:audit / system:audit:read 权限码并授予超级管理员角色。
INSERT IGNORE INTO sys_permission(id, permission_code, permission_name, resource_type, parent_id, sort_order, status)
VALUES (43, 'system:audit', '审计日志', 'menu', NULL, 7, 1),
       (44, 'system:audit:read', '审计日志查看', 'api', 43, 1, 1);
INSERT IGNORE INTO sys_role_permission(id, role_id, permission_id)
VALUES (43, 1, 43),
       (44, 1, 44);

-- 1.4 Git仓库分支缓存建表
CREATE TABLE IF NOT EXISTS `sys_repository_branch`
(
    `id`            bigint       NOT NULL COMMENT '分支记录ID',
    `repository_id` bigint       NOT NULL COMMENT '仓库ID',
    `branch_name`   varchar(255) NOT NULL COMMENT '分支名称',
    `is_default`    tinyint      NOT NULL DEFAULT '0' COMMENT '是否默认分支：1-是、0-否',
    `synced_at`     datetime              DEFAULT NULL COMMENT '本次同步时间',
    `is_delete`     tinyint      NOT NULL DEFAULT '0' COMMENT '逻辑删除：0-未删除、1-已删除',
    `created_at`    datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`    datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_repo_branch` (`repository_id`, `branch_name`),
    KEY `idx_repo_default` (`repository_id`, `is_default`),
    KEY `idx_is_delete` (`is_delete`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='Git仓库分支缓存';

-- 1.5 仓库凭证列扩容
-- SSH 私钥经 AES-GCM 加密后约 600 字符，原 VARCHAR(512) 无法容纳，扩容到 1024。
ALTER TABLE sys_repository
    MODIFY COLUMN credential_key VARCHAR(1024) NOT NULL COMMENT '认证密钥(加密存储)';

-- 1.6 仓库认证方式编码对齐
-- 后端 CredentialType 仅接受 access_token/username_password/ssh_key/signature_key/certificate/oauth2_client，
-- 将存量仓库与字典数据中的旧码 ssh/token/password 修正为后端枚举码，并同步列默认值与注释；
-- 全部按旧值匹配，可安全重复执行。
-- 第一组：存量仓库的认证方式旧码改为后端枚举码
UPDATE sys_repository
SET credential_type='ssh_key'
WHERE credential_type = 'ssh';
UPDATE sys_repository
SET credential_type='access_token'
WHERE credential_type = 'token';
UPDATE sys_repository
SET credential_type='username_password'
WHERE credential_type = 'password';
-- 第二组：credential_type 字典项的编码旧码改为后端枚举码
UPDATE sys_dict_data
SET dict_value='ssh_key'
WHERE dict_type = 'credential_type'
  AND dict_value = 'ssh';
UPDATE sys_dict_data
SET dict_value='access_token'
WHERE dict_type = 'credential_type'
  AND dict_value = 'token';
UPDATE sys_dict_data
SET dict_value='username_password'
WHERE dict_type = 'credential_type'
  AND dict_value = 'password';
-- 第三组：字典项文案与后端枚举描述保持一致
UPDATE sys_dict_data
SET dict_label='SSH 私钥'
WHERE dict_type = 'credential_type'
  AND dict_value = 'ssh_key'
  AND dict_label <> 'SSH 私钥';
UPDATE sys_dict_data
SET dict_label='访问令牌'
WHERE dict_type = 'credential_type'
  AND dict_value = 'access_token'
  AND dict_label <> '访问令牌';
UPDATE sys_dict_data
SET dict_label='用户名密码'
WHERE dict_type = 'credential_type'
  AND dict_value = 'username_password'
  AND dict_label <> '用户名密码';
-- 列默认值与注释对齐后端枚举（按默认值/注释判断，可重复执行）
SET @credential_type_needs_align := (SELECT COUNT(*)
                                     FROM information_schema.COLUMNS
                                     WHERE TABLE_SCHEMA = DATABASE()
                                       AND TABLE_NAME = 'sys_repository'
                                       AND COLUMN_NAME = 'credential_type'
                                       AND (COALESCE(COLUMN_DEFAULT, '') <> 'ssh_key' OR
                                            COLUMN_COMMENT NOT LIKE '%oauth2_client%'));
SET @ddl := IF(@credential_type_needs_align > 0,
               'ALTER TABLE sys_repository MODIFY COLUMN credential_type VARCHAR(32) NOT NULL DEFAULT ''ssh_key'' COMMENT ''认证方式: access_token/username_password/ssh_key/signature_key/certificate/oauth2_client''',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 1.7 credential_type 字典补齐
-- 后端枚举中的 signature_key、certificate、oauth2_client 在字典中缺失，
-- 导致认证方式下拉页面不可选；按枚举补齐字典项 160～162，INSERT IGNORE 按主键冲突跳过。
INSERT IGNORE INTO sys_dict_data(id, dict_type, dict_label, dict_value, sort_order, css_class)
VALUES (160, 'credential_type', '签名密钥对', 'signature_key', 4, NULL),
       (161, 'credential_type', '证书', 'certificate', 5, NULL),
       (162, 'credential_type', 'OAuth2 客户端凭据', 'oauth2_client', 6, NULL);

-- 1.8 字典表 created_by 字段顺序
SET @dict_type_created_by_pos := (SELECT ORDINAL_POSITION
                                  FROM information_schema.COLUMNS
                                  WHERE TABLE_SCHEMA = DATABASE()
                                    AND TABLE_NAME = 'sys_dict_type'
                                    AND COLUMN_NAME = 'created_by');
SET @dict_type_is_delete_pos := (SELECT ORDINAL_POSITION
                                 FROM information_schema.COLUMNS
                                 WHERE TABLE_SCHEMA = DATABASE()
                                   AND TABLE_NAME = 'sys_dict_type'
                                   AND COLUMN_NAME = 'is_delete');
SET @ddl := IF(@dict_type_created_by_pos > @dict_type_is_delete_pos,
               'ALTER TABLE sys_dict_type MODIFY COLUMN created_by BIGINT DEFAULT NULL COMMENT ''创建人ID'' AFTER status',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
SET @dict_data_created_by_pos := (SELECT ORDINAL_POSITION
                                  FROM information_schema.COLUMNS
                                  WHERE TABLE_SCHEMA = DATABASE()
                                    AND TABLE_NAME = 'sys_dict_data'
                                    AND COLUMN_NAME = 'created_by');
SET @dict_data_is_delete_pos := (SELECT ORDINAL_POSITION
                                 FROM information_schema.COLUMNS
                                 WHERE TABLE_SCHEMA = DATABASE()
                                   AND TABLE_NAME = 'sys_dict_data'
                                   AND COLUMN_NAME = 'is_delete');
SET @ddl := IF(@dict_data_created_by_pos > @dict_data_is_delete_pos,
               'ALTER TABLE sys_dict_data MODIFY COLUMN created_by BIGINT DEFAULT NULL COMMENT ''创建人ID'' AFTER status',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 软删后同名资源撞唯一键修复：为逻辑删除表补活动行唯一键
-- 先生成列收敛活动行键，逻辑删除后置 NULL；原不含 is_delete 的唯一键降级为普通索引；
-- 删除键、新增列与新增索引均按 information_schema 存在性判断，可重复执行。

-- 1.9 sys_user：uk_username → uk_active_username（活动行唯一键）
DROP TEMPORARY TABLE IF EXISTS tmp_sys_user_dup;
CREATE TEMPORARY TABLE tmp_sys_user_dup AS
SELECT id
FROM (SELECT id, ROW_NUMBER() OVER (PARTITION BY username ORDER BY id) AS rn FROM sys_user WHERE is_delete = 0) ranked
WHERE ranked.rn > 1;
UPDATE sys_user t JOIN tmp_sys_user_dup d ON t.id = d.id
SET t.is_delete=1,
    t.updated_at= CURRENT_TIMESTAMP;
DROP TEMPORARY TABLE IF EXISTS tmp_sys_user_dup;
SET @user_old_key_exists := (SELECT COUNT(*)
                             FROM information_schema.STATISTICS
                             WHERE TABLE_SCHEMA = DATABASE()
                               AND TABLE_NAME = 'sys_user'
                               AND INDEX_NAME = 'uk_username');
SET @ddl := IF(@user_old_key_exists > 0, 'ALTER TABLE sys_user DROP INDEX uk_username', 'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
SET @user_plain_idx_exists := (SELECT COUNT(*)
                               FROM information_schema.STATISTICS
                               WHERE TABLE_SCHEMA = DATABASE()
                                 AND TABLE_NAME = 'sys_user'
                                 AND INDEX_NAME = 'idx_username');
SET @ddl := IF(@user_plain_idx_exists = 0, 'ALTER TABLE sys_user ADD KEY idx_username (username)', 'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
SET @user_key_col_exists := (SELECT COUNT(*)
                             FROM information_schema.COLUMNS
                             WHERE TABLE_SCHEMA = DATABASE()
                               AND TABLE_NAME = 'sys_user'
                               AND COLUMN_NAME = 'active_username');
SET @ddl := IF(@user_key_col_exists = 0,
               'ALTER TABLE sys_user ADD COLUMN active_username VARCHAR(64) GENERATED ALWAYS AS (CASE WHEN is_delete=0 THEN username ELSE NULL END) STORED COMMENT ''活动行唯一键：用户名，逻辑删除后为NULL''',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
SET @user_key_idx_exists := (SELECT COUNT(*)
                             FROM information_schema.STATISTICS
                             WHERE TABLE_SCHEMA = DATABASE()
                               AND TABLE_NAME = 'sys_user'
                               AND INDEX_NAME = 'uk_active_username');
SET @ddl := IF(@user_key_idx_exists = 0, 'ALTER TABLE sys_user ADD UNIQUE KEY uk_active_username (active_username)',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 1.10 sys_role：uk_role_code → uk_active_role_code（活动行唯一键）
DROP TEMPORARY TABLE IF EXISTS tmp_sys_role_dup;
CREATE TEMPORARY TABLE tmp_sys_role_dup AS
SELECT id
FROM (SELECT id, ROW_NUMBER() OVER (PARTITION BY role_code ORDER BY id) AS rn FROM sys_role WHERE is_delete = 0) ranked
WHERE ranked.rn > 1;
UPDATE sys_role t JOIN tmp_sys_role_dup d ON t.id = d.id
SET t.is_delete=1,
    t.updated_at= CURRENT_TIMESTAMP;
DROP TEMPORARY TABLE IF EXISTS tmp_sys_role_dup;
SET @role_old_key_exists := (SELECT COUNT(*)
                             FROM information_schema.STATISTICS
                             WHERE TABLE_SCHEMA = DATABASE()
                               AND TABLE_NAME = 'sys_role'
                               AND INDEX_NAME = 'uk_role_code');
SET @ddl := IF(@role_old_key_exists > 0, 'ALTER TABLE sys_role DROP INDEX uk_role_code', 'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
SET @role_plain_idx_exists := (SELECT COUNT(*)
                               FROM information_schema.STATISTICS
                               WHERE TABLE_SCHEMA = DATABASE()
                                 AND TABLE_NAME = 'sys_role'
                                 AND INDEX_NAME = 'idx_role_code');
SET @ddl := IF(@role_plain_idx_exists = 0, 'ALTER TABLE sys_role ADD KEY idx_role_code (role_code)', 'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
SET @role_key_col_exists := (SELECT COUNT(*)
                             FROM information_schema.COLUMNS
                             WHERE TABLE_SCHEMA = DATABASE()
                               AND TABLE_NAME = 'sys_role'
                               AND COLUMN_NAME = 'active_role_code');
SET @ddl := IF(@role_key_col_exists = 0,
               'ALTER TABLE sys_role ADD COLUMN active_role_code VARCHAR(64) GENERATED ALWAYS AS (CASE WHEN is_delete=0 THEN role_code ELSE NULL END) STORED COMMENT ''活动行唯一键：角色编码，逻辑删除后为NULL''',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
SET @role_key_idx_exists := (SELECT COUNT(*)
                             FROM information_schema.STATISTICS
                             WHERE TABLE_SCHEMA = DATABASE()
                               AND TABLE_NAME = 'sys_role'
                               AND INDEX_NAME = 'uk_active_role_code');
SET @ddl := IF(@role_key_idx_exists = 0, 'ALTER TABLE sys_role ADD UNIQUE KEY uk_active_role_code (active_role_code)',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 1.11 sys_permission：uk_permission_code → uk_active_permission_code（活动行唯一键）
DROP TEMPORARY TABLE IF EXISTS tmp_sys_permission_dup;
CREATE TEMPORARY TABLE tmp_sys_permission_dup AS
SELECT id
FROM (SELECT id, ROW_NUMBER() OVER (PARTITION BY permission_code ORDER BY id) AS rn
      FROM sys_permission
      WHERE is_delete = 0) ranked
WHERE ranked.rn > 1;
UPDATE sys_permission t JOIN tmp_sys_permission_dup d ON t.id = d.id
SET t.is_delete=1,
    t.updated_at= CURRENT_TIMESTAMP;
DROP TEMPORARY TABLE IF EXISTS tmp_sys_permission_dup;
SET @perm_old_key_exists := (SELECT COUNT(*)
                             FROM information_schema.STATISTICS
                             WHERE TABLE_SCHEMA = DATABASE()
                               AND TABLE_NAME = 'sys_permission'
                               AND INDEX_NAME = 'uk_permission_code');
SET @ddl := IF(@perm_old_key_exists > 0, 'ALTER TABLE sys_permission DROP INDEX uk_permission_code', 'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
SET @perm_plain_idx_exists := (SELECT COUNT(*)
                               FROM information_schema.STATISTICS
                               WHERE TABLE_SCHEMA = DATABASE()
                                 AND TABLE_NAME = 'sys_permission'
                                 AND INDEX_NAME = 'idx_permission_code');
SET @ddl := IF(@perm_plain_idx_exists = 0, 'ALTER TABLE sys_permission ADD KEY idx_permission_code (permission_code)',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
SET @perm_key_col_exists := (SELECT COUNT(*)
                             FROM information_schema.COLUMNS
                             WHERE TABLE_SCHEMA = DATABASE()
                               AND TABLE_NAME = 'sys_permission'
                               AND COLUMN_NAME = 'active_permission_code');
SET @ddl := IF(@perm_key_col_exists = 0,
               'ALTER TABLE sys_permission ADD COLUMN active_permission_code VARCHAR(128) GENERATED ALWAYS AS (CASE WHEN is_delete=0 THEN permission_code ELSE NULL END) STORED COMMENT ''活动行唯一键：权限编码，逻辑删除后为NULL''',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
SET @perm_key_idx_exists := (SELECT COUNT(*)
                             FROM information_schema.STATISTICS
                             WHERE TABLE_SCHEMA = DATABASE()
                               AND TABLE_NAME = 'sys_permission'
                               AND INDEX_NAME = 'uk_active_permission_code');
SET @ddl := IF(@perm_key_idx_exists = 0,
               'ALTER TABLE sys_permission ADD UNIQUE KEY uk_active_permission_code (active_permission_code)',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 1.12 sys_environment：uk_env_code → uk_active_env_code（活动行唯一键）
DROP TEMPORARY TABLE IF EXISTS tmp_sys_environment_dup;
CREATE TEMPORARY TABLE tmp_sys_environment_dup AS
SELECT id
FROM (SELECT id, ROW_NUMBER() OVER (PARTITION BY env_code ORDER BY id) AS rn
      FROM sys_environment
      WHERE is_delete = 0) ranked
WHERE ranked.rn > 1;
UPDATE sys_environment t JOIN tmp_sys_environment_dup d ON t.id = d.id
SET t.is_delete=1,
    t.updated_at= CURRENT_TIMESTAMP;
DROP TEMPORARY TABLE IF EXISTS tmp_sys_environment_dup;
SET @env_old_key_exists := (SELECT COUNT(*)
                            FROM information_schema.STATISTICS
                            WHERE TABLE_SCHEMA = DATABASE()
                              AND TABLE_NAME = 'sys_environment'
                              AND INDEX_NAME = 'uk_env_code');
SET @ddl := IF(@env_old_key_exists > 0, 'ALTER TABLE sys_environment DROP INDEX uk_env_code', 'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
SET @env_plain_idx_exists := (SELECT COUNT(*)
                              FROM information_schema.STATISTICS
                              WHERE TABLE_SCHEMA = DATABASE()
                                AND TABLE_NAME = 'sys_environment'
                                AND INDEX_NAME = 'idx_env_code');
SET @ddl := IF(@env_plain_idx_exists = 0, 'ALTER TABLE sys_environment ADD KEY idx_env_code (env_code)', 'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
SET @env_key_col_exists := (SELECT COUNT(*)
                            FROM information_schema.COLUMNS
                            WHERE TABLE_SCHEMA = DATABASE()
                              AND TABLE_NAME = 'sys_environment'
                              AND COLUMN_NAME = 'active_env_code');
SET @ddl := IF(@env_key_col_exists = 0,
               'ALTER TABLE sys_environment ADD COLUMN active_env_code VARCHAR(64) GENERATED ALWAYS AS (CASE WHEN is_delete=0 THEN env_code ELSE NULL END) STORED COMMENT ''活动行唯一键：环境编码，逻辑删除后为NULL''',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
SET @env_key_idx_exists := (SELECT COUNT(*)
                            FROM information_schema.STATISTICS
                            WHERE TABLE_SCHEMA = DATABASE()
                              AND TABLE_NAME = 'sys_environment'
                              AND INDEX_NAME = 'uk_active_env_code');
SET @ddl :=
        IF(@env_key_idx_exists = 0, 'ALTER TABLE sys_environment ADD UNIQUE KEY uk_active_env_code (active_env_code)',
           'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 1.13 sys_dict_type：uk_dict_type → uk_active_dict_type（活动行唯一键）
DROP TEMPORARY TABLE IF EXISTS tmp_sys_dict_type_dup;
CREATE TEMPORARY TABLE tmp_sys_dict_type_dup AS
SELECT id
FROM (SELECT id, ROW_NUMBER() OVER (PARTITION BY dict_type ORDER BY id) AS rn
      FROM sys_dict_type
      WHERE is_delete = 0) ranked
WHERE ranked.rn > 1;
UPDATE sys_dict_type t JOIN tmp_sys_dict_type_dup d ON t.id = d.id
SET t.is_delete=1,
    t.updated_at= CURRENT_TIMESTAMP;
DROP TEMPORARY TABLE IF EXISTS tmp_sys_dict_type_dup;
SET @dict_type_old_key_exists := (SELECT COUNT(*)
                                  FROM information_schema.STATISTICS
                                  WHERE TABLE_SCHEMA = DATABASE()
                                    AND TABLE_NAME = 'sys_dict_type'
                                    AND INDEX_NAME = 'uk_dict_type');
SET @ddl := IF(@dict_type_old_key_exists > 0, 'ALTER TABLE sys_dict_type DROP INDEX uk_dict_type', 'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
SET @dict_type_plain_idx_exists := (SELECT COUNT(*)
                                    FROM information_schema.STATISTICS
                                    WHERE TABLE_SCHEMA = DATABASE()
                                      AND TABLE_NAME = 'sys_dict_type'
                                      AND INDEX_NAME = 'idx_dict_type');
SET @ddl :=
        IF(@dict_type_plain_idx_exists = 0, 'ALTER TABLE sys_dict_type ADD KEY idx_dict_type (dict_type)', 'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
SET @dict_type_key_col_exists := (SELECT COUNT(*)
                                  FROM information_schema.COLUMNS
                                  WHERE TABLE_SCHEMA = DATABASE()
                                    AND TABLE_NAME = 'sys_dict_type'
                                    AND COLUMN_NAME = 'active_dict_type');
SET @ddl := IF(@dict_type_key_col_exists = 0,
               'ALTER TABLE sys_dict_type ADD COLUMN active_dict_type VARCHAR(64) GENERATED ALWAYS AS (CASE WHEN is_delete=0 THEN dict_type ELSE NULL END) STORED COMMENT ''活动行唯一键：字典类型编码，逻辑删除后为NULL''',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
SET @dict_type_key_idx_exists := (SELECT COUNT(*)
                                  FROM information_schema.STATISTICS
                                  WHERE TABLE_SCHEMA = DATABASE()
                                    AND TABLE_NAME = 'sys_dict_type'
                                    AND INDEX_NAME = 'uk_active_dict_type');
SET @ddl := IF(@dict_type_key_idx_exists = 0,
               'ALTER TABLE sys_dict_type ADD UNIQUE KEY uk_active_dict_type (active_dict_type)', 'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 1.14 sys_dict_data：uk_type_value → uk_active_type_value（活动行唯一键）
DROP TEMPORARY TABLE IF EXISTS tmp_sys_dict_data_dup;
CREATE TEMPORARY TABLE tmp_sys_dict_data_dup AS
SELECT id
FROM (SELECT id, ROW_NUMBER() OVER (PARTITION BY dict_type,dict_value ORDER BY id) AS rn
      FROM sys_dict_data
      WHERE is_delete = 0) ranked
WHERE ranked.rn > 1;
UPDATE sys_dict_data t JOIN tmp_sys_dict_data_dup d ON t.id = d.id
SET t.is_delete=1,
    t.updated_at= CURRENT_TIMESTAMP;
DROP TEMPORARY TABLE IF EXISTS tmp_sys_dict_data_dup;
SET @dict_data_old_key_exists := (SELECT COUNT(*)
                                  FROM information_schema.STATISTICS
                                  WHERE TABLE_SCHEMA = DATABASE()
                                    AND TABLE_NAME = 'sys_dict_data'
                                    AND INDEX_NAME = 'uk_type_value');
SET @ddl := IF(@dict_data_old_key_exists > 0, 'ALTER TABLE sys_dict_data DROP INDEX uk_type_value', 'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
SET @dict_data_plain_idx_exists := (SELECT COUNT(*)
                                    FROM information_schema.STATISTICS
                                    WHERE TABLE_SCHEMA = DATABASE()
                                      AND TABLE_NAME = 'sys_dict_data'
                                      AND INDEX_NAME = 'idx_dict_type_value');
SET @ddl := IF(@dict_data_plain_idx_exists = 0,
               'ALTER TABLE sys_dict_data ADD KEY idx_dict_type_value (dict_type, dict_value)', 'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
SET @dict_data_key_col_exists := (SELECT COUNT(*)
                                  FROM information_schema.COLUMNS
                                  WHERE TABLE_SCHEMA = DATABASE()
                                    AND TABLE_NAME = 'sys_dict_data'
                                    AND COLUMN_NAME = 'active_type_value');
SET @ddl := IF(@dict_data_key_col_exists = 0,
               'ALTER TABLE sys_dict_data ADD COLUMN active_type_value VARCHAR(577) GENERATED ALWAYS AS (CASE WHEN is_delete=0 THEN CONCAT(dict_type, '':'', dict_value) ELSE NULL END) STORED COMMENT ''活动行唯一键：字典类型+字典值，逻辑删除后为NULL''',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
SET @dict_data_key_idx_exists := (SELECT COUNT(*)
                                  FROM information_schema.STATISTICS
                                  WHERE TABLE_SCHEMA = DATABASE()
                                    AND TABLE_NAME = 'sys_dict_data'
                                    AND INDEX_NAME = 'uk_active_type_value');
SET @ddl := IF(@dict_data_key_idx_exists = 0,
               'ALTER TABLE sys_dict_data ADD UNIQUE KEY uk_active_type_value (active_type_value)', 'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 1.15 字典数据：env_status 补齐
INSERT IGNORE INTO sys_dict_data(id, dict_type, dict_label, dict_value, sort_order, css_class)
VALUES (158, 'env_status', '启用', '1', 1, 'tag-green'),
       (159, 'env_status', '禁用', '0', 2, 'tag-gray');

-- 1.16 环境配置：dev 本地环境登记
-- 变更分析自动生成用例执行时需要环境提供 baseUrl（登录路径 /api/login 与环境 baseUrl 拼接后调用），
-- 登记 dev 本地人员报工系统环境，主键使用保留区段 900000000000002001 避免与雪花 ID 冲突；
-- 冲突时跳过，不覆盖页面已修改的配置。
INSERT IGNORE INTO sys_environment(id, env_code, env_name, base_url, description, status, is_delete)
VALUES (900000000000002001, 'dev', '人员报工系统本地环境', 'http://localhost:5174',
        '本地联调人员报工系统前端地址（Vite 开发服务），与 V8.2 登录配置配套', 1, 0);
