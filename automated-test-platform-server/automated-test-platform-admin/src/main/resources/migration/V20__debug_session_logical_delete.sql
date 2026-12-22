-- debug_session 补齐逻辑删除列与索引（对应 08 的 8.46、TD-184）
-- V17 已调整为审计日志公共字段，本脚本补回被覆盖时丢失的 debug_session 逻辑删除迁移
-- 按列/索引存在性判断，保证空库与存量库均可安全执行

SET
    @is_delete_col_exists := (SELECT COUNT(*)
                              FROM information_schema.COLUMNS
                              WHERE TABLE_SCHEMA = DATABASE()
                                AND TABLE_NAME = 'debug_session'
                                AND COLUMN_NAME = 'is_delete');

SET
    @ddl := IF(@is_delete_col_exists = 0,
               'ALTER TABLE debug_session ADD COLUMN is_delete TINYINT NOT NULL DEFAULT 0 COMMENT ''逻辑删除：0-未删除、1-已删除'' AFTER updated_at',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

SET
    @idx_exists := (SELECT COUNT(*)
                    FROM information_schema.STATISTICS
                    WHERE TABLE_SCHEMA = DATABASE()
                      AND TABLE_NAME = 'debug_session'
                      AND INDEX_NAME = 'idx_is_delete');

SET
    @ddl := IF(@idx_exists = 0, 'ALTER TABLE debug_session ADD KEY idx_is_delete (is_delete)', 'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;
