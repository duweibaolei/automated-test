-- Flyway V23：Git 仓库认证方式编码对齐后端枚举（TD-354）
--
-- 前端曾提交 ssh/token/password，后端 CredentialType 只接受
-- access_token/username_password/ssh_key/signature_key/certificate/oauth2_client，
-- 导致页面创建仓库固定返回 400「认证方式不合法」。
-- 本迁移把存量仓库、字典数据修正为新编码，并同步列默认值与注释。
-- 与 Database/01 的 1.7、Database/07 的字典项及 08_upgrade_existing_db.sql 的 8.50 保持一致。
-- 全部按旧值匹配，可安全重复执行；
-- 回滚：把新码改回 ssh/token/password，并恢复 DEFAULT 'ssh' 与旧注释。

-- ================================================================
-- 第一组：存量仓库的认证方式旧码改为后端枚举码
-- ================================================================
UPDATE sys_repository
SET credential_type='ssh_key'
WHERE credential_type = 'ssh';

UPDATE sys_repository
SET credential_type='access_token'
WHERE credential_type = 'token';

UPDATE sys_repository
SET credential_type='username_password'
WHERE credential_type = 'password';

-- ================================================================
-- 第二组：credential_type 字典项的编码旧码改为后端枚举码
-- ================================================================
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

-- ================================================================
-- 第三组：字典项文案与后端枚举描述保持一致
-- ================================================================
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

-- ================================================================
-- 列默认值与注释对齐后端枚举（按默认值/注释判断，可重复执行）
-- ================================================================
SET
    @credential_type_needs_align := (SELECT COUNT(*)
                                     FROM information_schema.COLUMNS
                                     WHERE TABLE_SCHEMA = DATABASE()
                                       AND TABLE_NAME = 'sys_repository'
                                       AND COLUMN_NAME = 'credential_type'
                                       AND (COALESCE(COLUMN_DEFAULT, '') <> 'ssh_key' OR
                                            COLUMN_COMMENT NOT LIKE '%oauth2_client%'));

SET
    @ddl := IF(@credential_type_needs_align > 0,
               'ALTER TABLE sys_repository MODIFY COLUMN credential_type VARCHAR(32) NOT NULL DEFAULT ''ssh_key'' COMMENT ''认证方式: access_token/username_password/ssh_key/signature_key/certificate/oauth2_client''',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;
