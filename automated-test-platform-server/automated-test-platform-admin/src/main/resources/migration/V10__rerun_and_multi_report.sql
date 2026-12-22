-- Flyway V10：任务重跑与一任务多报告
--
-- 用途：为 test_task / task_execution 增加执行次数，为 test_report 增加代表执行记录与执行次数，
-- 并把报告唯一性从 task_id 维度改为 execution_id 维度
--
-- 兼容两种库：空库按 V1-V9 建库后执行本文件；存量库 baseline-version=8 后只执行 V9 与本文件。
-- 全部语句带存在性判断，可安全重跑；不要修改 V9 已有内容，避免 Flyway 校验和冲突

-- ================================================================
-- 10.1 test_task：执行次数
-- ================================================================
SET
    @col_exists := (SELECT COUNT(*)
                    FROM information_schema.COLUMNS
                    WHERE TABLE_SCHEMA = DATABASE()
                      AND TABLE_NAME = 'test_task'
                      AND COLUMN_NAME = 'attempt_no');

SET
    @ddl := IF(@col_exists = 0,
               'ALTER TABLE test_task ADD COLUMN attempt_no INT NOT NULL DEFAULT 1 COMMENT ''执行次数（同一任务重跑时递增）'' AFTER retry_count',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

-- ================================================================
-- 10.2 task_execution：执行次数与 (task_id, attempt_no) 索引
-- ================================================================
SET
    @col_exists := (SELECT COUNT(*)
                    FROM information_schema.COLUMNS
                    WHERE TABLE_SCHEMA = DATABASE()
                      AND TABLE_NAME = 'task_execution'
                      AND COLUMN_NAME = 'attempt_no');

SET
    @ddl := IF(@col_exists = 0,
               'ALTER TABLE task_execution ADD COLUMN attempt_no INT NOT NULL DEFAULT 1 COMMENT ''任务执行次数（与所属任务一致）'' AFTER retry_index',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

SET
    @idx_exists := (SELECT COUNT(*)
                    FROM information_schema.STATISTICS
                    WHERE TABLE_SCHEMA = DATABASE()
                      AND TABLE_NAME = 'task_execution'
                      AND INDEX_NAME = 'idx_task_attempt');

SET
    @ddl := IF(@idx_exists = 0, 'ALTER TABLE task_execution ADD KEY idx_task_attempt (task_id, attempt_no)',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

-- ================================================================
-- 10.3 test_report：代表执行记录与执行次数
-- ================================================================
SET
    @col_exists := (SELECT COUNT(*)
                    FROM information_schema.COLUMNS
                    WHERE TABLE_SCHEMA = DATABASE()
                      AND TABLE_NAME = 'test_report'
                      AND COLUMN_NAME = 'execution_id');

SET
    @ddl := IF(@col_exists = 0,
               'ALTER TABLE test_report ADD COLUMN execution_id BIGINT DEFAULT NULL COMMENT ''代表执行记录ID（该轮最后一条执行记录），报告唯一性按执行记录保证'' AFTER task_id',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

SET
    @col_exists := (SELECT COUNT(*)
                    FROM information_schema.COLUMNS
                    WHERE TABLE_SCHEMA = DATABASE()
                      AND TABLE_NAME = 'test_report'
                      AND COLUMN_NAME = 'attempt_no');

SET
    @ddl := IF(@col_exists = 0,
               'ALTER TABLE test_report ADD COLUMN attempt_no INT NOT NULL DEFAULT 1 COMMENT ''任务执行次数，同一任务重跑时递增'' AFTER execution_id',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

-- ================================================================
-- 10.4 存量任务报告回填代表执行记录：取任务最后一条未删除的执行记录
-- ================================================================
UPDATE test_report r JOIN (SELECT task_id, MAX(id) AS execution_id
                           FROM task_execution
                           WHERE is_delete = 0
                           GROUP BY task_id) e
    ON e.task_id = r.task_id
SET r.execution_id=e.execution_id
WHERE r.report_type = 'task'
  AND r.execution_id IS NULL
  AND r.is_delete = 0;

-- ================================================================
-- 10.5 报告唯一性从 task_id 维度改为 execution_id 维度
-- ================================================================
SET
    @idx_exists := (SELECT COUNT(*)
                    FROM information_schema.STATISTICS
                    WHERE TABLE_SCHEMA = DATABASE()
                      AND TABLE_NAME = 'test_report'
                      AND INDEX_NAME = 'uk_task_id_active');

SET
    @ddl := IF(@idx_exists > 0, 'ALTER TABLE test_report DROP INDEX uk_task_id_active', 'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

SET
    @idx_exists := (SELECT COUNT(*)
                    FROM information_schema.STATISTICS
                    WHERE TABLE_SCHEMA = DATABASE()
                      AND TABLE_NAME = 'test_report'
                      AND INDEX_NAME = 'uk_execution_id_active');

SET
    @ddl := IF(@idx_exists = 0,
               'ALTER TABLE test_report ADD UNIQUE KEY uk_execution_id_active ((IF(is_delete=0, execution_id, NULL)))',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

SET
    @idx_exists := (SELECT COUNT(*)
                    FROM information_schema.STATISTICS
                    WHERE TABLE_SCHEMA = DATABASE()
                      AND TABLE_NAME = 'test_report'
                      AND INDEX_NAME = 'idx_task_attempt');

SET
    @ddl := IF(@idx_exists = 0, 'ALTER TABLE test_report ADD KEY idx_task_attempt (task_id, attempt_no)', 'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;
