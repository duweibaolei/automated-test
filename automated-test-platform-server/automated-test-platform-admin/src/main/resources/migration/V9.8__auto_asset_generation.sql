-- Flyway V9.8：变更分析自动资产生成结构对齐
--
-- 1. business_link 增加来源变更分析标识与索引，支撑自动生成业务链路的幂等与追溯
-- 2. case_tag 增加标签分类与索引，支撑标签体系分类维度
-- 3. 字典 tag_category 补齐来源、场景、风险、模块、自定义

-- 1.1 business_link 增加 analysis_id 列
SET @bl_col_exists := (SELECT COUNT(*)
                       FROM information_schema.COLUMNS
                       WHERE TABLE_SCHEMA = DATABASE()
                         AND TABLE_NAME = 'business_link'
                         AND COLUMN_NAME = 'analysis_id');
SET @ddl := IF(@bl_col_exists = 0,
               'ALTER TABLE business_link ADD COLUMN analysis_id BIGINT DEFAULT NULL COMMENT ''来源变更分析ID'' AFTER source',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 1.2 business_link 增加 analysis_id 索引
SET @bl_idx_exists := (SELECT COUNT(*)
                       FROM information_schema.STATISTICS
                       WHERE TABLE_SCHEMA = DATABASE()
                         AND TABLE_NAME = 'business_link'
                         AND INDEX_NAME = 'idx_analysis_id');
SET @ddl := IF(@bl_idx_exists = 0,
               'ALTER TABLE business_link ADD INDEX idx_analysis_id (analysis_id)',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 2.1 case_tag 增加 category 列
SET @ct_col_exists := (SELECT COUNT(*)
                       FROM information_schema.COLUMNS
                       WHERE TABLE_SCHEMA = DATABASE()
                         AND TABLE_NAME = 'case_tag'
                         AND COLUMN_NAME = 'category');
SET @ddl := IF(@ct_col_exists = 0,
               'ALTER TABLE case_tag ADD COLUMN category VARCHAR(32) NOT NULL DEFAULT ''custom'' COMMENT ''标签分类：source-来源、scene-场景、risk-风险、module-模块、custom-自定义'' AFTER tag_color',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 2.2 case_tag 增加 category 索引
SET @ct_idx_exists := (SELECT COUNT(*)
                       FROM information_schema.STATISTICS
                       WHERE TABLE_SCHEMA = DATABASE()
                         AND TABLE_NAME = 'case_tag'
                         AND INDEX_NAME = 'idx_category');
SET @ddl := IF(@ct_idx_exists = 0,
               'ALTER TABLE case_tag ADD INDEX idx_category (category)',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 3.1 字典类型 tag_category
INSERT INTO sys_dict_type (id, dict_type, dict_name, description, status, created_by, is_delete)
SELECT 29, 'tag_category', '标签分类', '用例标签的分类维度', 1, NULL, 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_type WHERE dict_type = 'tag_category');

-- 3.2 字典数据 tag_category
INSERT IGNORE INTO sys_dict_data (id, dict_type, dict_label, dict_value, sort_order, css_class, description, status,
                                  is_delete)
VALUES (166, 'tag_category', '来源', 'source', 1, NULL, '标签来源维度', 1, 0),
       (167, 'tag_category', '场景', 'scene', 2, NULL, '标签场景维度', 1, 0),
       (168, 'tag_category', '风险', 'risk', 3, NULL, '标签风险维度', 1, 0),
       (169, 'tag_category', '模块', 'module', 4, NULL, '标签模块维度', 1, 0),
       (170, 'tag_category', '自定义', 'custom', 5, NULL, '人工自定义标签', 1, 0);
