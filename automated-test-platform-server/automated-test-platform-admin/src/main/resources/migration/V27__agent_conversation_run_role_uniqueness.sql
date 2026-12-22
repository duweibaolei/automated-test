-- agent_conversation：编排运行维度的活动行唯一键（TD-333，对应升级脚本 8.54）
-- 背景：existsByRunId（run_id + role=master）判重后插入，并发轮询可能写入两条 master 会话；
-- 表上只有普通索引 idx_run_id，无唯一约束。按 (run_id, role) 收敛活动行唯一键，
-- user/master 各一次回写被唯一键兜底，role=agent 的过程消息 run_id 为空不参与约束
-- 可重复执行：新增列与新增索引均按 information_schema 存在性判断

DROP
    TEMPORARY TABLE IF EXISTS tmp_agent_conversation_dup;

CREATE
    TEMPORARY TABLE tmp_agent_conversation_dup AS
SELECT id
FROM (SELECT id,
             ROW_NUMBER() OVER (PARTITION BY run_id,role ORDER BY id) AS rn
      FROM agent_conversation
      WHERE is_delete = 0
        AND run_id IS NOT NULL) ranked
WHERE ranked.rn > 1;

UPDATE agent_conversation t JOIN tmp_agent_conversation_dup d
    ON t.id = d.id
SET t.is_delete=1,
    t.updated_at= CURRENT_TIMESTAMP;

DROP
    TEMPORARY TABLE IF EXISTS tmp_agent_conversation_dup;

SET
    @conv_key_col_exists := (SELECT COUNT(*)
                             FROM information_schema.COLUMNS
                             WHERE TABLE_SCHEMA = DATABASE()
                               AND TABLE_NAME = 'agent_conversation'
                               AND COLUMN_NAME = 'active_run_role');

SET
    @ddl := IF(@conv_key_col_exists = 0,
               'ALTER TABLE agent_conversation ADD COLUMN active_run_role VARCHAR(81) GENERATED ALWAYS AS (CASE WHEN is_delete=0 AND run_id IS NOT NULL THEN CONCAT(run_id, '':'', role) ELSE NULL END) STORED COMMENT ''活动行唯一键：编排运行ID+角色，逻辑删除或过程消息（run_id 为空）为NULL''',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

SET
    @conv_key_idx_exists := (SELECT COUNT(*)
                             FROM information_schema.STATISTICS
                             WHERE TABLE_SCHEMA = DATABASE()
                               AND TABLE_NAME = 'agent_conversation'
                               AND INDEX_NAME = 'uk_active_run_role');

SET
    @ddl := IF(@conv_key_idx_exists = 0,
               'ALTER TABLE agent_conversation ADD UNIQUE KEY uk_active_run_role (active_run_role)', 'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;
