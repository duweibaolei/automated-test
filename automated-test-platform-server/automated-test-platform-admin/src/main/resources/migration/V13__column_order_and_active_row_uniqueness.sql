-- 字典字段顺序、摘要/生成来源与活动行唯一键（TD-076 / TD-110 / TD-117 / TD-118 / TD-120 / TD-159 / TD-172）

-- ================================================================
-- 字典表 created_by 字段顺序（TD-076）
-- ================================================================
SET
    @dict_type_created_by_pos := (SELECT ORDINAL_POSITION
                                  FROM information_schema.COLUMNS
                                  WHERE TABLE_SCHEMA = DATABASE()
                                    AND TABLE_NAME = 'sys_dict_type'
                                    AND COLUMN_NAME = 'created_by');

SET
    @dict_type_is_delete_pos := (SELECT ORDINAL_POSITION
                                 FROM information_schema.COLUMNS
                                 WHERE TABLE_SCHEMA = DATABASE()
                                   AND TABLE_NAME = 'sys_dict_type'
                                   AND COLUMN_NAME = 'is_delete');

SET
    @ddl := IF(@dict_type_created_by_pos > @dict_type_is_delete_pos,
               'ALTER TABLE sys_dict_type MODIFY COLUMN created_by BIGINT DEFAULT NULL COMMENT ''创建人ID'' AFTER status',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

SET
    @dict_data_created_by_pos := (SELECT ORDINAL_POSITION
                                  FROM information_schema.COLUMNS
                                  WHERE TABLE_SCHEMA = DATABASE()
                                    AND TABLE_NAME = 'sys_dict_data'
                                    AND COLUMN_NAME = 'created_by');

SET
    @dict_data_is_delete_pos := (SELECT ORDINAL_POSITION
                                 FROM information_schema.COLUMNS
                                 WHERE TABLE_SCHEMA = DATABASE()
                                   AND TABLE_NAME = 'sys_dict_data'
                                   AND COLUMN_NAME = 'is_delete');

SET
    @ddl := IF(@dict_data_created_by_pos > @dict_data_is_delete_pos,
               'ALTER TABLE sys_dict_data MODIFY COLUMN created_by BIGINT DEFAULT NULL COMMENT ''创建人ID'' AFTER status',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

-- ================================================================
-- change_analysis：AI 摘要来源（TD-110）
-- ================================================================
SET
    @analysis_summary_source_col_exists := (SELECT COUNT(*)
                                            FROM information_schema.COLUMNS
                                            WHERE TABLE_SCHEMA = DATABASE()
                                              AND TABLE_NAME = 'change_analysis'
                                              AND COLUMN_NAME = 'ai_summary_source');

SET
    @ddl := IF(@analysis_summary_source_col_exists = 0,
               'ALTER TABLE change_analysis ADD COLUMN ai_summary_source VARCHAR(16) DEFAULT NULL COMMENT ''AI摘要来源：llm-真实模型、heuristic-服务内启发式，NULL 表示历史数据未记录'' AFTER ai_summary_error',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

-- ================================================================
-- test_case：项目/版本归属、AI 生成来源与活动行唯一键（TD-117 / TD-118 / TD-120）
-- ================================================================
SET
    @tc_project_col_exists := (SELECT COUNT(*)
                               FROM information_schema.COLUMNS
                               WHERE TABLE_SCHEMA = DATABASE()
                                 AND TABLE_NAME = 'test_case'
                                 AND COLUMN_NAME = 'project_id');

SET
    @ddl := IF(@tc_project_col_exists = 0,
               'ALTER TABLE test_case ADD COLUMN project_id BIGINT DEFAULT NULL COMMENT ''项目ID，NULL 表示未归属项目'' AFTER env_id',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

SET
    @tc_version_col_exists := (SELECT COUNT(*)
                               FROM information_schema.COLUMNS
                               WHERE TABLE_SCHEMA = DATABASE()
                                 AND TABLE_NAME = 'test_case'
                                 AND COLUMN_NAME = 'version_id');

SET
    @ddl := IF(@tc_version_col_exists = 0,
               'ALTER TABLE test_case ADD COLUMN version_id BIGINT DEFAULT NULL COMMENT ''需求版本ID，NULL 表示未归属版本'' AFTER project_id',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

SET
    @tc_generation_source_col_exists := (SELECT COUNT(*)
                                         FROM information_schema.COLUMNS
                                         WHERE TABLE_SCHEMA = DATABASE()
                                           AND TABLE_NAME = 'test_case'
                                           AND COLUMN_NAME = 'generation_source');

SET
    @ddl := IF(@tc_generation_source_col_exists = 0,
               'ALTER TABLE test_case ADD COLUMN generation_source VARCHAR(16) DEFAULT NULL COMMENT ''AI生成来源：llm/heuristic，NULL 表示非AI生成'' AFTER source',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

DROP
    TEMPORARY TABLE IF EXISTS tmp_test_case_dup;

CREATE
    TEMPORARY TABLE tmp_test_case_dup AS
SELECT id
FROM (SELECT id,
             ROW_NUMBER() OVER (PARTITION BY IFNULL(project_id, 0),IFNULL(version_id, 0),IFNULL(module_name, ''),case_name ORDER BY id) AS rn
      FROM test_case
      WHERE is_delete = 0) ranked
WHERE ranked.rn > 1;

UPDATE test_case t JOIN tmp_test_case_dup d
    ON t.id = d.id
SET t.is_delete=1,
    t.updated_at= CURRENT_TIMESTAMP;

DROP
    TEMPORARY TABLE IF EXISTS tmp_test_case_dup;

SET
    @tc_active_key_col_exists := (SELECT COUNT(*)
                                  FROM information_schema.COLUMNS
                                  WHERE TABLE_SCHEMA = DATABASE()
                                    AND TABLE_NAME = 'test_case'
                                    AND COLUMN_NAME = 'active_case_key');

SET
    @ddl := IF(@tc_active_key_col_exists = 0,
               'ALTER TABLE test_case ADD COLUMN active_case_key VARCHAR(384) GENERATED ALWAYS AS (CASE WHEN is_delete=0 THEN CONCAT(IFNULL(project_id, 0), '':'', IFNULL(version_id, 0), '':'', IFNULL(module_name, ''''), '':'', case_name) ELSE NULL END) STORED COMMENT ''活动行唯一键：项目+版本+模块+用例名，逻辑删除后为NULL''',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

SET
    @tc_active_key_idx_exists := (SELECT COUNT(*)
                                  FROM information_schema.STATISTICS
                                  WHERE TABLE_SCHEMA = DATABASE()
                                    AND TABLE_NAME = 'test_case'
                                    AND INDEX_NAME = 'uk_active_case');

SET
    @ddl := IF(@tc_active_key_idx_exists = 0, 'ALTER TABLE test_case ADD UNIQUE KEY uk_active_case (active_case_key)',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

-- ================================================================
-- agent_memory：活动行去重键（TD-159）
-- ================================================================
DROP
    TEMPORARY TABLE IF EXISTS tmp_agent_memory_dup;

CREATE
    TEMPORARY TABLE tmp_agent_memory_dup AS
SELECT source_type, pattern_key, MIN(id) AS keep_id, SUM(hit_count) AS total_hits
FROM agent_memory
WHERE is_delete = 0
  AND pattern_key IS NOT NULL
GROUP BY source_type, pattern_key
HAVING COUNT(*) > 1;

UPDATE agent_memory m JOIN tmp_agent_memory_dup d
    ON m.id = d.keep_id
SET m.hit_count=d.total_hits;

UPDATE agent_memory m JOIN tmp_agent_memory_dup d
    ON m.source_type = d.source_type AND m.pattern_key = d.pattern_key AND m.id <> d.keep_id
SET m.is_delete=1,
    m.updated_at= CURRENT_TIMESTAMP;

DROP
    TEMPORARY TABLE IF EXISTS tmp_agent_memory_dup;

SET
    @mem_active_key_col_exists := (SELECT COUNT(*)
                                   FROM information_schema.COLUMNS
                                   WHERE TABLE_SCHEMA = DATABASE()
                                     AND TABLE_NAME = 'agent_memory'
                                     AND COLUMN_NAME = 'active_pattern_key');

SET
    @ddl := IF(@mem_active_key_col_exists = 0,
               'ALTER TABLE agent_memory ADD COLUMN active_pattern_key VARCHAR(320) GENERATED ALWAYS AS (CASE WHEN is_delete=0 AND pattern_key IS NOT NULL THEN CONCAT(source_type, '':'', pattern_key) ELSE NULL END) STORED COMMENT ''活动行去重键：来源类型+模式键，逻辑删除或空键为NULL''',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

SET
    @mem_active_key_idx_exists := (SELECT COUNT(*)
                                   FROM information_schema.STATISTICS
                                   WHERE TABLE_SCHEMA = DATABASE()
                                     AND TABLE_NAME = 'agent_memory'
                                     AND INDEX_NAME = 'uk_active_pattern');

SET
    @ddl := IF(@mem_active_key_idx_exists = 0,
               'ALTER TABLE agent_memory ADD UNIQUE KEY uk_active_pattern (active_pattern_key)', 'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

-- ================================================================
-- page_element：活动行定位键（TD-172）
-- ================================================================
DROP
    TEMPORARY TABLE IF EXISTS tmp_page_element_dup;

CREATE
    TEMPORARY TABLE tmp_page_element_dup AS
SELECT id
FROM (SELECT id,
             ROW_NUMBER() OVER (PARTITION BY IFNULL(page_name, ''),locator_type,locator_value ORDER BY id) AS rn
      FROM page_element
      WHERE is_delete = 0) ranked
WHERE ranked.rn > 1;

UPDATE page_element e JOIN tmp_page_element_dup d
    ON e.id = d.id
SET e.is_delete=1,
    e.updated_at= CURRENT_TIMESTAMP;

DROP
    TEMPORARY TABLE IF EXISTS tmp_page_element_dup;

SET
    @pe_page_key_col_exists := (SELECT COUNT(*)
                                FROM information_schema.COLUMNS
                                WHERE TABLE_SCHEMA = DATABASE()
                                  AND TABLE_NAME = 'page_element'
                                  AND COLUMN_NAME = 'page_key');

SET
    @ddl := IF(@pe_page_key_col_exists = 0,
               'ALTER TABLE page_element ADD COLUMN page_key CHAR(64) GENERATED ALWAYS AS (CASE WHEN is_delete=0 THEN SHA2(CONCAT(IFNULL(page_name, ''''), ''|'', locator_type, ''|'', locator_value), 256) ELSE NULL END) STORED COMMENT ''活动行定位键：页面+定位类型+定位值的SHA-256，逻辑删除后为NULL''',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

SET
    @pe_page_key_idx_exists := (SELECT COUNT(*)
                                FROM information_schema.STATISTICS
                                WHERE TABLE_SCHEMA = DATABASE()
                                  AND TABLE_NAME = 'page_element'
                                  AND INDEX_NAME = 'uk_page_key');

SET
    @ddl := IF(@pe_page_key_idx_exists = 0, 'ALTER TABLE page_element ADD UNIQUE KEY uk_page_key (page_key)',
               'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;
