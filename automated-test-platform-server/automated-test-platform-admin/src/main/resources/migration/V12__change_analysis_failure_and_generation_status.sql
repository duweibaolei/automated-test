-- 变更分析失败原因与 AI 用例生成状态（TD-091 / TD-121）

SET
    @analysis_failure_col_exists := (SELECT COUNT(*)
                                     FROM information_schema.COLUMNS
                                     WHERE TABLE_SCHEMA = DATABASE()
                                       AND TABLE_NAME = 'change_analysis'
                                       AND COLUMN_NAME = 'failure_reason');

SET
    @ddl := IF(@analysis_failure_col_exists = 0,
               'ALTER TABLE change_analysis ADD COLUMN failure_reason VARCHAR(512) DEFAULT NULL COMMENT ''失败原因，仅在 status=failed 时有值'' AFTER manual_description',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

SET
    @analysis_gen_status_col_exists := (SELECT COUNT(*)
                                        FROM information_schema.COLUMNS
                                        WHERE TABLE_SCHEMA = DATABASE()
                                          AND TABLE_NAME = 'change_analysis'
                                          AND COLUMN_NAME = 'case_generation_status');

SET
    @ddl := IF(@analysis_gen_status_col_exists = 0,
               'ALTER TABLE change_analysis ADD COLUMN case_generation_status VARCHAR(16) NOT NULL DEFAULT ''pending'' COMMENT ''AI用例生成状态：pending/generating/generated/skipped/failed'' AFTER failure_reason',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;
