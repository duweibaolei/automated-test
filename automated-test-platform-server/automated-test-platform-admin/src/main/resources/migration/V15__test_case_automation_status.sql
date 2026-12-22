-- 用例自动化状态独立列（TD-103）

SET
    @tc_automation_status_col_exists := (SELECT COUNT(*)
                                         FROM information_schema.COLUMNS
                                         WHERE TABLE_SCHEMA = DATABASE()
                                           AND TABLE_NAME = 'test_case'
                                           AND COLUMN_NAME = 'automation_status');

SET
    @ddl := IF(@tc_automation_status_col_exists = 0,
               'ALTER TABLE test_case ADD COLUMN automation_status VARCHAR(16) DEFAULT NULL COMMENT ''自动化状态：automated/partial/manual/unknown，由 source 派生'' AFTER source',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

SET
    @tc_automation_status_idx_exists := (SELECT COUNT(*)
                                         FROM information_schema.STATISTICS
                                         WHERE TABLE_SCHEMA = DATABASE()
                                           AND TABLE_NAME = 'test_case'
                                           AND INDEX_NAME = 'idx_automation_status');

SET
    @ddl := IF(@tc_automation_status_idx_exists = 0,
               'ALTER TABLE test_case ADD KEY idx_automation_status (automation_status)', 'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

UPDATE test_case
SET automation_status=CASE source
                          WHEN 'auto' THEN 'automated'
                          WHEN 'hybrid' THEN 'partial'
                          WHEN 'manual' THEN 'manual'
                          ELSE 'unknown' END
WHERE automation_status IS NULL;
