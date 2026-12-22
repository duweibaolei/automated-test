-- Flyway V22：影响关系图数据字段（TD-259 分期一）
-- affected_scope 记录引擎返回的关联文件，change_analysis 记录本次变更文件列表；
-- 新列均放在业务字段末尾，保持 id -> 业务字段 -> is_delete -> created_at -> updated_at 的顺序

-- ================================================================
-- affected_scope：影响范围关联文件列表
-- ================================================================
SET
    @as_related_files_col_exists := (SELECT COUNT(*)
                                     FROM information_schema.COLUMNS
                                     WHERE TABLE_SCHEMA = DATABASE()
                                       AND TABLE_NAME = 'affected_scope'
                                       AND COLUMN_NAME = 'related_files');

SET
    @ddl := IF(@as_related_files_col_exists = 0,
               'ALTER TABLE affected_scope ADD COLUMN related_files JSON DEFAULT NULL COMMENT ''关联文件路径列表 JSON，引擎未返回时为空'' AFTER manual_adjusted_at',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

-- ================================================================
-- change_analysis：本次变更文件列表
-- ================================================================
SET
    @ca_changed_file_list_col_exists := (SELECT COUNT(*)
                                         FROM information_schema.COLUMNS
                                         WHERE TABLE_SCHEMA = DATABASE()
                                           AND TABLE_NAME = 'change_analysis'
                                           AND COLUMN_NAME = 'changed_file_list');

SET
    @ddl := IF(@ca_changed_file_list_col_exists = 0,
               'ALTER TABLE change_analysis ADD COLUMN changed_file_list JSON DEFAULT NULL COMMENT ''变更文件路径列表 JSON，供 AI 与影响关系图使用'' AFTER diff_patch_truncated',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;
