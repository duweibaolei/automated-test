-- 操作审计日志补充公共字段：状态与更新时间
-- created_at 已在 V1 中存在，本脚本只补齐缺失字段，不修改历史迁移。
-- 通过 information_schema 判断列是否存在，保证重复执行不报错。

SET
    @status_col_exists := (SELECT COUNT(*)
                           FROM information_schema.COLUMNS
                           WHERE TABLE_SCHEMA = DATABASE()
                             AND TABLE_NAME = 'sys_audit_log'
                             AND COLUMN_NAME = 'status');

SET
    @ddl := IF(@status_col_exists = 0,
               'ALTER TABLE sys_audit_log ADD COLUMN status TINYINT NOT NULL DEFAULT 1 COMMENT ''状态：1-启用、0-禁用'' AFTER result',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

SET
    @updated_at_col_exists := (SELECT COUNT(*)
                               FROM information_schema.COLUMNS
                               WHERE TABLE_SCHEMA = DATABASE()
                                 AND TABLE_NAME = 'sys_audit_log'
                                 AND COLUMN_NAME = 'updated_at');

SET
    @ddl := IF(@updated_at_col_exists = 0,
               'ALTER TABLE sys_audit_log ADD COLUMN updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT ''更新时间'' AFTER created_at',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;
