-- debug_session 逻辑删除列顺序对齐：id -> 业务字段 -> is_delete -> created_at -> updated_at
-- 兼容历史 V4 建表或 V20 补列形成的存量库：仅当 is_delete 排在 created_at 之后时重排
-- 按列位置判断，保证空库与存量库均可安全执行

SET
    @reorder_needed := (SELECT COUNT(*)
                        FROM information_schema.COLUMNS is_delete_col
                                 JOIN information_schema.COLUMNS created_at_col
                                      ON created_at_col.TABLE_SCHEMA = is_delete_col.TABLE_SCHEMA AND
                                         created_at_col.TABLE_NAME = is_delete_col.TABLE_NAME
                        WHERE is_delete_col.TABLE_SCHEMA = DATABASE()
                          AND is_delete_col.TABLE_NAME = 'debug_session'
                          AND is_delete_col.COLUMN_NAME = 'is_delete'
                          AND created_at_col.COLUMN_NAME = 'created_at'
                          AND is_delete_col.ORDINAL_POSITION > created_at_col.ORDINAL_POSITION);

SET
    @ddl := IF(@reorder_needed > 0,
               'ALTER TABLE debug_session MODIFY COLUMN is_delete TINYINT NOT NULL DEFAULT 0 COMMENT ''逻辑删除：0-未删除、1-已删除'' AFTER created_by',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;
