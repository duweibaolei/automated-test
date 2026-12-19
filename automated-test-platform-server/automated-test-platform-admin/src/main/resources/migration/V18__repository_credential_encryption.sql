-- 仓库凭证列扩容以容纳 AES-GCM 密文（TD-186）
--
-- SSH 私钥明文约 419 字节, 加密后为 v1: + Base64(12 字节 IV + 密文 + 16 字节 Tag),
-- 约 600 字符, 原 VARCHAR(512) 无法容纳。
-- 与 Database/01 的 1.8 及 08_upgrade_existing_db.sql 的 8.47 保持一致。
-- 回滚: 先确认无超长密文, 再 ALTER TABLE sys_repository MODIFY credential_key VARCHAR(512)。

ALTER TABLE sys_repository MODIFY COLUMN credential_key VARCHAR (
    1024
) NOT NULL COMMENT '认证密钥(加密存储)';
