-- Flyway V33：变更分析 AI 用例生成失败原因（对应升级脚本 8.60）
--
-- 自动生成用例异步执行时记录全部失败或部分失败的摘要原因，便于页面查看与告警排查；
-- 按列存在性判断，可重复执行
-- 回滚：ALTER TABLE change_analysis DROP COLUMN case_generation_error;

SET
    @analysis_gen_error_col_exists := (SELECT COUNT(*)
                                       FROM information_schema.COLUMNS
                                       WHERE TABLE_SCHEMA = DATABASE()
                                         AND TABLE_NAME = 'change_analysis'
                                         AND COLUMN_NAME = 'case_generation_error');

SET
    @ddl := IF(@analysis_gen_error_col_exists = 0,
               'ALTER TABLE change_analysis ADD COLUMN case_generation_error VARCHAR(512) DEFAULT NULL COMMENT ''AI用例生成失败或部分失败原因'' AFTER case_generation_status',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;
