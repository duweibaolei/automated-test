-- Flyway V9.6：智能体域存量结构对齐

-- 6.1 agent_conversation：编排运行 ID
SET @col_exists := (SELECT COUNT(*)
                    FROM information_schema.COLUMNS
                    WHERE TABLE_SCHEMA = DATABASE()
                      AND TABLE_NAME = 'agent_conversation'
                      AND COLUMN_NAME = 'run_id');
SET @ddl := IF(@col_exists = 0,
               'ALTER TABLE agent_conversation ADD COLUMN run_id VARCHAR(64) DEFAULT NULL COMMENT ''编排运行ID（一次总Agent编排）'' AFTER session_id',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
SET @idx_exists := (SELECT COUNT(*)
                    FROM information_schema.STATISTICS
                    WHERE TABLE_SCHEMA = DATABASE()
                      AND TABLE_NAME = 'agent_conversation'
                      AND INDEX_NAME = 'idx_run_id');
SET @ddl := IF(@idx_exists = 0, 'ALTER TABLE agent_conversation ADD INDEX idx_run_id (run_id)', 'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 6.2 agent_conversation / agent_memory：注释对齐
ALTER TABLE agent_conversation
    MODIFY COLUMN role VARCHAR(16) NOT NULL COMMENT '角色：user/agent/master/system';
ALTER TABLE agent_memory
    MODIFY COLUMN source_type VARCHAR(32) NOT NULL COMMENT '来源类型：risk_analysis/summary/root_cause/case_generation/manual_mark';

-- 6.3 agent_tool_call：编排运行 ID
SET @agent_tool_run_col_exists := (SELECT COUNT(*)
                                   FROM information_schema.COLUMNS
                                   WHERE TABLE_SCHEMA = DATABASE()
                                     AND TABLE_NAME = 'agent_tool_call'
                                     AND COLUMN_NAME = 'run_id');
SET @ddl := IF(@agent_tool_run_col_exists = 0,
               'ALTER TABLE agent_tool_call ADD COLUMN run_id VARCHAR(64) DEFAULT NULL COMMENT ''编排运行ID（一次总Agent编排）'' AFTER session_id',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
SET @agent_tool_run_idx_exists := (SELECT COUNT(*)
                                   FROM information_schema.STATISTICS
                                   WHERE TABLE_SCHEMA = DATABASE()
                                     AND TABLE_NAME = 'agent_tool_call'
                                     AND INDEX_NAME = 'idx_run_id');
SET @ddl := IF(@agent_tool_run_idx_exists = 0, 'ALTER TABLE agent_tool_call ADD INDEX idx_run_id (run_id)', 'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 6.4 Agent 编排权限码（读写）
INSERT INTO sys_permission(id, permission_code, permission_name, resource_type, parent_id, sort_order, status)
SELECT 28, 'test:agent:read', 'Agent 编排查看', 'api', NULL, 1, 1
WHERE NOT EXISTS(SELECT 1 FROM sys_permission WHERE id = 28);
INSERT INTO sys_permission(id, permission_code, permission_name, resource_type, parent_id, sort_order, status)
SELECT 29, 'test:agent:write', 'Agent 编排触发', 'api', NULL, 2, 1
WHERE NOT EXISTS(SELECT 1 FROM sys_permission WHERE id = 29);
INSERT INTO sys_role_permission(id, role_id, permission_id)
SELECT 28, 1, 28
FROM DUAL
WHERE NOT EXISTS(SELECT 1 FROM sys_role_permission WHERE id = 28);
INSERT INTO sys_role_permission(id, role_id, permission_id)
SELECT 29, 1, 29
FROM DUAL
WHERE NOT EXISTS(SELECT 1 FROM sys_role_permission WHERE id = 29);

-- 6.5 Agent 会话历史与记忆权限码（菜单/接口/按钮）
INSERT INTO sys_permission(id, permission_code, permission_name, resource_type, parent_id, sort_order, status)
SELECT 30, 'test:conversation', 'Agent 会话历史', 'menu', NULL, 10, 1
WHERE NOT EXISTS(SELECT 1 FROM sys_permission WHERE id = 30);
INSERT INTO sys_permission(id, permission_code, permission_name, resource_type, parent_id, sort_order, status)
SELECT 31, 'test:conversation:read', '会话查看', 'api', 30, 1, 1
WHERE NOT EXISTS(SELECT 1 FROM sys_permission WHERE id = 31);
INSERT INTO sys_permission(id, permission_code, permission_name, resource_type, parent_id, sort_order, status)
SELECT 32, 'test:conversation:detail', '会话详情', 'button', 30, 2, 1
WHERE NOT EXISTS(SELECT 1 FROM sys_permission WHERE id = 32);
INSERT INTO sys_permission(id, permission_code, permission_name, resource_type, parent_id, sort_order, status)
SELECT 33, 'test:memory', 'Agent 记忆', 'menu', NULL, 11, 1
WHERE NOT EXISTS(SELECT 1 FROM sys_permission WHERE id = 33);
INSERT INTO sys_permission(id, permission_code, permission_name, resource_type, parent_id, sort_order, status)
SELECT 34, 'test:memory:read', '记忆查看', 'api', 33, 1, 1
WHERE NOT EXISTS(SELECT 1 FROM sys_permission WHERE id = 34);
INSERT INTO sys_permission(id, permission_code, permission_name, resource_type, parent_id, sort_order, status)
SELECT 35, 'test:memory:detail', '记忆详情', 'button', 33, 2, 1
WHERE NOT EXISTS(SELECT 1 FROM sys_permission WHERE id = 35);
INSERT INTO sys_role_permission(id, role_id, permission_id)
SELECT 30, 1, 30
FROM DUAL
WHERE NOT EXISTS(SELECT 1 FROM sys_role_permission WHERE id = 30);
INSERT INTO sys_role_permission(id, role_id, permission_id)
SELECT 31, 1, 31
FROM DUAL
WHERE NOT EXISTS(SELECT 1 FROM sys_role_permission WHERE id = 31);
INSERT INTO sys_role_permission(id, role_id, permission_id)
SELECT 32, 1, 32
FROM DUAL
WHERE NOT EXISTS(SELECT 1 FROM sys_role_permission WHERE id = 32);
INSERT INTO sys_role_permission(id, role_id, permission_id)
SELECT 33, 1, 33
FROM DUAL
WHERE NOT EXISTS(SELECT 1 FROM sys_role_permission WHERE id = 33);
INSERT INTO sys_role_permission(id, role_id, permission_id)
SELECT 34, 1, 34
FROM DUAL
WHERE NOT EXISTS(SELECT 1 FROM sys_role_permission WHERE id = 34);
INSERT INTO sys_role_permission(id, role_id, permission_id)
SELECT 35, 1, 35
FROM DUAL
WHERE NOT EXISTS(SELECT 1 FROM sys_role_permission WHERE id = 35);

-- 6.6 agent_memory：记忆向量化
-- 为 agent_memory 补齐向量列（content_checksum、embedding_model、dim、embedding）并将 pattern_value 文本化；
-- 按列存在性判断，可重复执行。
SET @mem_checksum_exists := (SELECT COUNT(*)
                             FROM information_schema.COLUMNS
                             WHERE TABLE_SCHEMA = DATABASE()
                               AND TABLE_NAME = 'agent_memory'
                               AND COLUMN_NAME = 'content_checksum');
SET @ddl := IF(@mem_checksum_exists = 0,
               'ALTER TABLE agent_memory ADD COLUMN content_checksum CHAR(64) NOT NULL DEFAULT '''' COMMENT ''记忆文本SHA-256（十六进制）'' AFTER hit_count',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
SET @mem_model_exists := (SELECT COUNT(*)
                          FROM information_schema.COLUMNS
                          WHERE TABLE_SCHEMA = DATABASE()
                            AND TABLE_NAME = 'agent_memory'
                            AND COLUMN_NAME = 'embedding_model');
SET @ddl := IF(@mem_model_exists = 0,
               'ALTER TABLE agent_memory ADD COLUMN embedding_model VARCHAR(128) NOT NULL DEFAULT '''' COMMENT ''向量模型名称'' AFTER content_checksum',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
SET @mem_dim_exists := (SELECT COUNT(*)
                        FROM information_schema.COLUMNS
                        WHERE TABLE_SCHEMA = DATABASE()
                          AND TABLE_NAME = 'agent_memory'
                          AND COLUMN_NAME = 'dim');
SET @ddl := IF(@mem_dim_exists = 0,
               'ALTER TABLE agent_memory ADD COLUMN dim INT NOT NULL DEFAULT 0 COMMENT ''向量维度'' AFTER embedding_model',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
SET @mem_embedding_exists := (SELECT COUNT(*)
                              FROM information_schema.COLUMNS
                              WHERE TABLE_SCHEMA = DATABASE()
                                AND TABLE_NAME = 'agent_memory'
                                AND COLUMN_NAME = 'embedding');
SET @ddl := IF(@mem_embedding_exists = 0,
               'ALTER TABLE agent_memory ADD COLUMN embedding MEDIUMBLOB NULL COMMENT ''向量：小端 float32 原始字节，长度=dim*4'' AFTER dim',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
SET @mem_value_type := (SELECT DATA_TYPE
                        FROM information_schema.COLUMNS
                        WHERE TABLE_SCHEMA = DATABASE()
                          AND TABLE_NAME = 'agent_memory'
                          AND COLUMN_NAME = 'pattern_value');
SET @ddl := IF(@mem_value_type IS NOT NULL AND @mem_value_type <> 'mediumtext',
               'ALTER TABLE agent_memory MODIFY COLUMN pattern_value MEDIUMTEXT NULL COMMENT ''模式值（自由文本，供语义召回）''',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
SET @mem_embedding_idx := (SELECT COUNT(*)
                           FROM information_schema.STATISTICS
                           WHERE TABLE_SCHEMA = DATABASE()
                             AND TABLE_NAME = 'agent_memory'
                             AND INDEX_NAME = 'idx_embedding_model');
SET @ddl := IF(@mem_embedding_idx = 0, 'ALTER TABLE agent_memory ADD KEY idx_embedding_model (embedding_model)',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 6.7 agent_memory：uk_active_pattern（活动行去重键）
DROP TEMPORARY TABLE IF EXISTS tmp_agent_memory_dup;
CREATE TEMPORARY TABLE tmp_agent_memory_dup AS
SELECT source_type, pattern_key, MIN(id) AS keep_id, SUM(hit_count) AS total_hits
FROM agent_memory
WHERE is_delete = 0
  AND pattern_key IS NOT NULL
GROUP BY source_type, pattern_key
HAVING COUNT(*) > 1;
UPDATE agent_memory m JOIN tmp_agent_memory_dup d ON m.id = d.keep_id
SET m.hit_count=d.total_hits;
UPDATE agent_memory m JOIN tmp_agent_memory_dup d ON m.source_type = d.source_type AND m.pattern_key = d.pattern_key AND
                                                     m.id <> d.keep_id
SET m.is_delete=1,
    m.updated_at= CURRENT_TIMESTAMP;
DROP TEMPORARY TABLE IF EXISTS tmp_agent_memory_dup;
SET @mem_active_key_col_exists := (SELECT COUNT(*)
                                   FROM information_schema.COLUMNS
                                   WHERE TABLE_SCHEMA = DATABASE()
                                     AND TABLE_NAME = 'agent_memory'
                                     AND COLUMN_NAME = 'active_pattern_key');
SET @ddl := IF(@mem_active_key_col_exists = 0,
               'ALTER TABLE agent_memory ADD COLUMN active_pattern_key VARCHAR(320) GENERATED ALWAYS AS (CASE WHEN is_delete=0 AND pattern_key IS NOT NULL THEN CONCAT(source_type, '':'', pattern_key) ELSE NULL END) STORED COMMENT ''活动行去重键：来源类型+模式键，逻辑删除或空键为NULL''',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
SET @mem_active_key_idx_exists := (SELECT COUNT(*)
                                   FROM information_schema.STATISTICS
                                   WHERE TABLE_SCHEMA = DATABASE()
                                     AND TABLE_NAME = 'agent_memory'
                                     AND INDEX_NAME = 'uk_active_pattern');
SET @ddl := IF(@mem_active_key_idx_exists = 0,
               'ALTER TABLE agent_memory ADD UNIQUE KEY uk_active_pattern (active_pattern_key)', 'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 6.8 agent_conversation：活动行唯一键 uk_active_run_role
-- 背景：existsByRunId（run_id + role=master）判重后插入，并发轮询可能写入两条 master 会话；
-- 表上只有普通索引 idx_run_id，无唯一约束。按 (run_id, role) 收敛活动行唯一键，
-- user/master 各一次回写被唯一键兜底，role=agent 的过程消息 run_id 为空不参与约束
-- 可重复执行：新增列与新增索引均按 information_schema 存在性判断
DROP TEMPORARY TABLE IF EXISTS tmp_agent_conversation_dup;
CREATE TEMPORARY TABLE tmp_agent_conversation_dup AS
SELECT id
FROM (SELECT id, ROW_NUMBER() OVER (PARTITION BY run_id,role ORDER BY id) AS rn
      FROM agent_conversation
      WHERE is_delete = 0
        AND run_id IS NOT NULL) ranked
WHERE ranked.rn > 1;
UPDATE agent_conversation t JOIN tmp_agent_conversation_dup d ON t.id = d.id
SET t.is_delete=1,
    t.updated_at= CURRENT_TIMESTAMP;
DROP TEMPORARY TABLE IF EXISTS tmp_agent_conversation_dup;
SET @conv_key_col_exists := (SELECT COUNT(*)
                             FROM information_schema.COLUMNS
                             WHERE TABLE_SCHEMA = DATABASE()
                               AND TABLE_NAME = 'agent_conversation'
                               AND COLUMN_NAME = 'active_run_role');
SET @ddl := IF(@conv_key_col_exists = 0,
               'ALTER TABLE agent_conversation ADD COLUMN active_run_role VARCHAR(81) GENERATED ALWAYS AS (CASE WHEN is_delete=0 AND run_id IS NOT NULL THEN CONCAT(run_id, '':'', role) ELSE NULL END) STORED COMMENT ''活动行唯一键：编排运行ID+角色，逻辑删除或过程消息（run_id 为空）为NULL''',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
SET @conv_key_idx_exists := (SELECT COUNT(*)
                             FROM information_schema.STATISTICS
                             WHERE TABLE_SCHEMA = DATABASE()
                               AND TABLE_NAME = 'agent_conversation'
                               AND INDEX_NAME = 'uk_active_run_role');
SET @ddl := IF(@conv_key_idx_exists = 0,
               'ALTER TABLE agent_conversation ADD UNIQUE KEY uk_active_run_role (active_run_role)', 'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
