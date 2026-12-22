-- 影响范围圈选人工增删与覆盖（TD-104 / D-17）

SET
    @as_selection_source_col_exists := (SELECT COUNT(*)
                                        FROM information_schema.COLUMNS
                                        WHERE TABLE_SCHEMA = DATABASE()
                                          AND TABLE_NAME = 'affected_scope'
                                          AND COLUMN_NAME = 'selection_source');

SET
    @ddl := IF(@as_selection_source_col_exists = 0,
               'ALTER TABLE affected_scope ADD COLUMN selection_source VARCHAR(16) NOT NULL DEFAULT ''auto'' COMMENT ''条目来源：auto-自动分析、manual-人工新增或覆盖'' AFTER selected_for_regression, ADD COLUMN auto_selected_for_regression TINYINT DEFAULT NULL COMMENT ''自动基线快照，支持恢复自动；人工新增行为 NULL'' AFTER selection_source, ADD COLUMN manual_reason VARCHAR(512) DEFAULT NULL COMMENT ''人工调整/新增原因'' AFTER auto_selected_for_regression, ADD COLUMN manual_user_id BIGINT DEFAULT NULL COMMENT ''最后人工操作人 ID'' AFTER manual_reason, ADD COLUMN manual_adjusted_at DATETIME DEFAULT NULL COMMENT ''最后人工操作时间'' AFTER manual_user_id',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

UPDATE affected_scope
SET auto_selected_for_regression=selected_for_regression
WHERE auto_selected_for_regression IS NULL
  AND selection_source = 'auto';
