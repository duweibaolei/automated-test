-- Flyway V9.3：测试管理域存量结构对齐

-- 3.1 case_analysis_relation：旧结构迁移
-- 旧结构：affected_type(impacted/need_update/need_new) + resolved
-- 新结构：affected_type(added/modified/deleted/risk_affected) + handling_status
SET @handling_exists := (SELECT COUNT(*)
                         FROM information_schema.COLUMNS
                         WHERE TABLE_SCHEMA = DATABASE()
                           AND TABLE_NAME = 'case_analysis_relation'
                           AND COLUMN_NAME = 'handling_status');
SET @ddl := IF(@handling_exists = 0,
               'ALTER TABLE case_analysis_relation ADD COLUMN handling_status VARCHAR(16) DEFAULT NULL COMMENT ''处理状态：pending-待处理、tested-已测试、bypassed-已绕过'' AFTER affected_type',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
SET @resolved_exists := (SELECT COUNT(*)
                         FROM information_schema.COLUMNS
                         WHERE TABLE_SCHEMA = DATABASE()
                           AND TABLE_NAME = 'case_analysis_relation'
                           AND COLUMN_NAME = 'resolved');
SET @ddl := IF(@resolved_exists > 0,
               'UPDATE case_analysis_relation SET handling_status=CASE WHEN resolved=1 THEN ''tested'' ELSE ''pending'' END WHERE handling_status IS NULL',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
-- 旧受影响类型值统一归档到新枚举，可安全重复执行
UPDATE case_analysis_relation
SET affected_type=CASE affected_type
                      WHEN 'impacted' THEN 'modified'
                      WHEN 'need_update' THEN 'modified'
                      WHEN 'need_new' THEN 'added'
                      ELSE affected_type END
WHERE affected_type IN ('impacted', 'need_update', 'need_new');
ALTER TABLE case_analysis_relation
    MODIFY COLUMN affected_type VARCHAR(32) NOT NULL DEFAULT 'modified' COMMENT '影响类型：added-新增影响、modified-修改影响、deleted-删除影响、risk_affected-风险影响';
SET @idx_exists := (SELECT COUNT(*)
                    FROM information_schema.STATISTICS
                    WHERE TABLE_SCHEMA = DATABASE()
                      AND TABLE_NAME = 'case_analysis_relation'
                      AND INDEX_NAME = 'idx_handling_status');
SET @ddl := IF(@idx_exists = 0, 'ALTER TABLE case_analysis_relation ADD INDEX idx_handling_status (handling_status)',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
SET @ddl := IF(@resolved_exists > 0, 'ALTER TABLE case_analysis_relation DROP COLUMN resolved', 'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 3.2 case_scope_relation：缺失表补建
-- 存量库可能缺少该表，以 IF NOT EXISTS 补建。
CREATE TABLE IF NOT EXISTS `case_scope_relation`
(
    `id`                 bigint       NOT NULL COMMENT '匹配规则ID',
    `case_id`            bigint       NOT NULL COMMENT '用例ID',
    `scope_type`         varchar(32)  NOT NULL COMMENT '范围类型：frontend_page/frontend_component/backend_api/backend_service/database_table',
    `scope_path_pattern` varchar(512) NOT NULL COMMENT '范围路径模式：精确值或以*结尾的前缀',
    `is_delete`          tinyint      NOT NULL DEFAULT '0' COMMENT '逻辑删除：0-未删除、1-已删除',
    `created_at`         datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`         datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_case_scope` (`case_id`, `scope_type`, `scope_path_pattern`),
    KEY `idx_scope_type` (`scope_type`),
    KEY `idx_is_delete` (`is_delete`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='用例与影响范围匹配规则';

-- 3.3 case_scope_relation：注释对齐
ALTER TABLE case_scope_relation
    MODIFY COLUMN scope_type VARCHAR(32) NOT NULL COMMENT '范围类型：frontend_page/frontend_component/backend_api/backend_service/database_table',
    MODIFY COLUMN scope_path_pattern VARCHAR(512) NOT NULL COMMENT '范围路径模式：精确值或以*结尾的前缀',
    MODIFY COLUMN is_delete TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除、1-已删除',
    MODIFY COLUMN created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    MODIFY COLUMN updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间';

-- 3.4 affected_type 字典旧值修正
UPDATE sys_dict_data
SET dict_label='新增影响',
    dict_value='added',
    sort_order=1,
    css_class='tag-blue'
WHERE id = 43
  AND dict_type = 'affected_type';
UPDATE sys_dict_data
SET dict_label='修改影响',
    dict_value='modified',
    sort_order=2,
    css_class='tag-orange'
WHERE id = 44
  AND dict_type = 'affected_type';
UPDATE sys_dict_data
SET dict_label='删除影响',
    dict_value='deleted',
    sort_order=3,
    css_class='tag-red'
WHERE id = 45
  AND dict_type = 'affected_type';
INSERT INTO sys_dict_data(id, dict_type, dict_label, dict_value, sort_order, css_class)
SELECT 90, 'affected_type', '风险影响', 'risk_affected', 4, 'tag-orange'
WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE id = 90);

-- 3.5 env_variable：敏感标识
SET @col_exists := (SELECT COUNT(*)
                    FROM information_schema.COLUMNS
                    WHERE TABLE_SCHEMA = DATABASE()
                      AND TABLE_NAME = 'env_variable'
                      AND COLUMN_NAME = 'is_secret');
SET @ddl := IF(@col_exists = 0,
               'ALTER TABLE env_variable ADD COLUMN is_secret TINYINT NOT NULL DEFAULT 0 COMMENT ''是否敏感变量：0-否、1-是'' AFTER description',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 3.6 case_data_set_relation：用例与测试数据集关联表
CREATE TABLE IF NOT EXISTS `case_data_set_relation`
(
    `id`          bigint   NOT NULL COMMENT '关联ID',
    `case_id`     bigint   NOT NULL COMMENT '用例ID',
    `data_set_id` bigint   NOT NULL COMMENT '数据集ID',
    `is_delete`   tinyint  NOT NULL DEFAULT '0' COMMENT '逻辑删除：0-未删除、1-已删除',
    `created_at`  datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`  datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_case_dataset` (`case_id`, `data_set_id`),
    KEY `idx_data_set_id` (`data_set_id`),
    KEY `idx_is_delete` (`is_delete`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='用例与测试数据集关联';

-- 3.7 env_variable：全局唯一性修复
-- 执行前先确认没有重复的 (COALESCE(env_id,0), var_key)
SET @idx_exists := (SELECT COUNT(*)
                    FROM information_schema.STATISTICS
                    WHERE TABLE_SCHEMA = DATABASE()
                      AND TABLE_NAME = 'env_variable'
                      AND INDEX_NAME = 'uk_env_key');
SET @old_idx_exists := (SELECT COUNT(*)
                        FROM information_schema.STATISTICS
                        WHERE TABLE_SCHEMA = DATABASE()
                          AND TABLE_NAME = 'env_variable'
                          AND INDEX_NAME = 'uk_env_key'
                          AND (EXPRESSION IS NULL OR EXPRESSION = ''));
SET @ddl := CASE
                WHEN @old_idx_exists > 0
                    THEN 'ALTER TABLE env_variable DROP INDEX uk_env_key, ADD UNIQUE KEY uk_env_key ((COALESCE(env_id, 0)), var_key)'
                WHEN @idx_exists = 0
                    THEN 'ALTER TABLE env_variable ADD UNIQUE KEY uk_env_key ((COALESCE(env_id, 0)), var_key)'
                ELSE 'SELECT 1' END;
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 3.8 env_variable：敏感变量加密扩容
SET @var_len := (SELECT CHARACTER_MAXIMUM_LENGTH
                 FROM information_schema.COLUMNS
                 WHERE TABLE_SCHEMA = DATABASE()
                   AND TABLE_NAME = 'env_variable'
                   AND COLUMN_NAME = 'var_value');
SET @var_comment := (SELECT COLUMN_COMMENT
                     FROM information_schema.COLUMNS
                     WHERE TABLE_SCHEMA = DATABASE()
                       AND TABLE_NAME = 'env_variable'
                       AND COLUMN_NAME = 'var_value');
SET @ddl := IF(@var_len IS NOT NULL AND (@var_len < 1024 OR @var_comment <> '变量值（敏感变量存 v1: 前缀 AES-GCM 密文）'),
               'ALTER TABLE env_variable MODIFY COLUMN var_value VARCHAR(1024) NOT NULL COMMENT ''变量值（敏感变量存 v1: 前缀 AES-GCM 密文）''',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 3.9 source_type 字典补充「外部导入」
INSERT INTO sys_dict_data(id, dict_type, dict_label, dict_value, sort_order, css_class)
SELECT 91, 'source_type', '外部导入', 'imported', 4, 'tag-blue'
FROM DUAL
WHERE NOT EXISTS(SELECT 1 FROM sys_dict_data WHERE id = 91);
UPDATE sys_dict_type
SET description='用例/元素/链路的来源: auto/manual/hybrid/imported'
WHERE dict_type = 'source_type'
  AND description NOT LIKE '%imported%';

-- 3.10 test_case：项目/版本归属、AI 生成来源与活动行唯一键
SET @tc_project_col_exists := (SELECT COUNT(*)
                               FROM information_schema.COLUMNS
                               WHERE TABLE_SCHEMA = DATABASE()
                                 AND TABLE_NAME = 'test_case'
                                 AND COLUMN_NAME = 'project_id');
SET @ddl := IF(@tc_project_col_exists = 0,
               'ALTER TABLE test_case ADD COLUMN project_id BIGINT DEFAULT NULL COMMENT ''项目ID，NULL 表示未归属项目'' AFTER env_id',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
SET @tc_version_col_exists := (SELECT COUNT(*)
                               FROM information_schema.COLUMNS
                               WHERE TABLE_SCHEMA = DATABASE()
                                 AND TABLE_NAME = 'test_case'
                                 AND COLUMN_NAME = 'version_id');
SET @ddl := IF(@tc_version_col_exists = 0,
               'ALTER TABLE test_case ADD COLUMN version_id BIGINT DEFAULT NULL COMMENT ''需求版本ID，NULL 表示未归属版本'' AFTER project_id',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
SET @tc_generation_source_col_exists := (SELECT COUNT(*)
                                         FROM information_schema.COLUMNS
                                         WHERE TABLE_SCHEMA = DATABASE()
                                           AND TABLE_NAME = 'test_case'
                                           AND COLUMN_NAME = 'generation_source');
SET @ddl := IF(@tc_generation_source_col_exists = 0,
               'ALTER TABLE test_case ADD COLUMN generation_source VARCHAR(16) DEFAULT NULL COMMENT ''AI生成来源：llm/heuristic，NULL 表示非AI生成'' AFTER source',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
DROP TEMPORARY TABLE IF EXISTS tmp_test_case_dup;
CREATE TEMPORARY TABLE tmp_test_case_dup AS
SELECT id
FROM (SELECT id,
             ROW_NUMBER() OVER (PARTITION BY IFNULL(project_id, 0),IFNULL(version_id, 0),IFNULL(module_name, ''),case_name ORDER BY id) AS rn
      FROM test_case
      WHERE is_delete = 0) ranked
WHERE ranked.rn > 1;

UPDATE test_case t JOIN tmp_test_case_dup d ON t.id = d.id
SET t.is_delete=1,
    t.updated_at= CURRENT_TIMESTAMP;

DROP TEMPORARY TABLE IF EXISTS tmp_test_case_dup;
SET @tc_active_key_col_exists := (SELECT COUNT(*)
                                  FROM information_schema.COLUMNS
                                  WHERE TABLE_SCHEMA = DATABASE()
                                    AND TABLE_NAME = 'test_case'
                                    AND COLUMN_NAME = 'active_case_key');
SET @ddl := IF(@tc_active_key_col_exists = 0,
               'ALTER TABLE test_case ADD COLUMN active_case_key VARCHAR(384) GENERATED ALWAYS AS (CASE WHEN is_delete=0 THEN CONCAT(IFNULL(project_id, 0), '':'', IFNULL(version_id, 0), '':'', IFNULL(module_name, ''''), '':'', case_name) ELSE NULL END) STORED COMMENT ''活动行唯一键：项目+版本+模块+用例名，逻辑删除后为NULL''',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
SET @tc_active_key_idx_exists := (SELECT COUNT(*)
                                  FROM information_schema.STATISTICS
                                  WHERE TABLE_SCHEMA = DATABASE()
                                    AND TABLE_NAME = 'test_case'
                                    AND INDEX_NAME = 'uk_active_case');
SET @ddl := IF(@tc_active_key_idx_exists = 0, 'ALTER TABLE test_case ADD UNIQUE KEY uk_active_case (active_case_key)',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 3.11 test_case：自动化状态独立列
SET @tc_automation_status_col_exists := (SELECT COUNT(*)
                                         FROM information_schema.COLUMNS
                                         WHERE TABLE_SCHEMA = DATABASE()
                                           AND TABLE_NAME = 'test_case'
                                           AND COLUMN_NAME = 'automation_status');
SET @ddl := IF(@tc_automation_status_col_exists = 0,
               'ALTER TABLE test_case ADD COLUMN automation_status VARCHAR(16) DEFAULT NULL COMMENT ''自动化状态：automated/partial/manual/unknown，由 source 派生'' AFTER source',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
SET @tc_automation_status_idx_exists := (SELECT COUNT(*)
                                         FROM information_schema.STATISTICS
                                         WHERE TABLE_SCHEMA = DATABASE()
                                           AND TABLE_NAME = 'test_case'
                                           AND INDEX_NAME = 'idx_automation_status');
SET @ddl := IF(@tc_automation_status_idx_exists = 0,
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

-- 3.12 page_element：活动行定位键
DROP TEMPORARY TABLE IF EXISTS tmp_page_element_dup;
CREATE TEMPORARY TABLE tmp_page_element_dup AS
SELECT id
FROM (SELECT id, ROW_NUMBER() OVER (PARTITION BY IFNULL(page_name, ''),locator_type,locator_value ORDER BY id) AS rn
      FROM page_element
      WHERE is_delete = 0) ranked
WHERE ranked.rn > 1;
UPDATE page_element e JOIN tmp_page_element_dup d ON e.id = d.id
SET e.is_delete=1,
    e.updated_at= CURRENT_TIMESTAMP;

DROP TEMPORARY TABLE IF EXISTS tmp_page_element_dup;
SET @pe_page_key_col_exists := (SELECT COUNT(*)
                                FROM information_schema.COLUMNS
                                WHERE TABLE_SCHEMA = DATABASE()
                                  AND TABLE_NAME = 'page_element'
                                  AND COLUMN_NAME = 'page_key');
SET @ddl := IF(@pe_page_key_col_exists = 0,
               'ALTER TABLE page_element ADD COLUMN page_key CHAR(64) GENERATED ALWAYS AS (CASE WHEN is_delete=0 THEN SHA2(CONCAT(IFNULL(page_name, ''''), ''|'', locator_type, ''|'', locator_value), 256) ELSE NULL END) STORED COMMENT ''活动行定位键：页面+定位类型+定位值的SHA-256，逻辑删除后为NULL''',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
SET @pe_page_key_idx_exists := (SELECT COUNT(*)
                                FROM information_schema.STATISTICS
                                WHERE TABLE_SCHEMA = DATABASE()
                                  AND TABLE_NAME = 'page_element'
                                  AND INDEX_NAME = 'uk_page_key');
SET @ddl :=
        IF(@pe_page_key_idx_exists = 0, 'ALTER TABLE page_element ADD UNIQUE KEY uk_page_key (page_key)', 'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 3.13 用例步骤相关字典补齐（action_type / assert_type / locator_type / case_status）
INSERT IGNORE INTO sys_dict_data(id, dict_type, dict_label, dict_value, sort_order, css_class)
VALUES (103, 'action_type', '页面刷新', 'reload', 9, NULL),
       (104, 'action_type', '浏览器后退', 'goBack', 10, NULL),
       (105, 'action_type', '浏览器前进', 'goForward', 11, NULL),
       (106, 'action_type', '双击', 'dblClick', 12, NULL),
       (107, 'action_type', '右键', 'rightClick', 13, NULL),
       (108, 'action_type', '输入文本', 'type', 14, NULL),
       (109, 'action_type', '清空输入', 'clear', 15, NULL),
       (110, 'action_type', '选择选项', 'selectOption', 16, NULL),
       (111, 'action_type', '勾选', 'check', 17, NULL),
       (112, 'action_type', '取消勾选', 'uncheck', 18, NULL),
       (113, 'action_type', '按键', 'pressKey', 19, NULL),
       (114, 'action_type', '快捷键', 'hotkey', 20, NULL),
       (115, 'action_type', '拖拽', 'dragAndDrop', 21, NULL),
       (116, 'action_type', '切换标签页', 'switchTab', 22, NULL),
       (117, 'action_type', '关闭标签页', 'closeTab', 23, NULL),
       (118, 'action_type', '切换框架', 'switchFrame', 24, NULL),
       (119, 'action_type', '等待元素', 'waitForElement', 25, NULL),
       (120, 'action_type', '上传文件', 'uploadFile', 26, NULL),
       (121, 'action_type', '下载文件', 'downloadFile', 27, NULL),
       (122, 'action_type', '执行脚本', 'executeScript', 28, NULL),
       (123, 'assert_type', '元素存在', 'exists', 6, NULL),
       (124, 'assert_type', '元素不存在', 'not_exists', 7, NULL),
       (125, 'assert_type', '元素隐藏', 'hidden', 8, NULL),
       (126, 'assert_type', '元素显示', 'displayed', 9, NULL),
       (127, 'assert_type', '元素启用', 'enabled', 10, NULL),
       (128, 'assert_type', '元素禁用', 'disabled', 11, NULL),
       (129, 'assert_type', '元素选中', 'selected', 12, NULL),
       (130, 'assert_type', '文本等于', 'text_equals', 13, NULL),
       (131, 'assert_type', '文本包含', 'text_contains', 14, NULL),
       (132, 'assert_type', '文本以...开头', 'text_starts_with', 15, NULL),
       (133, 'assert_type', '文本以...结尾', 'text_ends_with', 16, NULL),
       (134, 'assert_type', '拥有属性', 'has_attribute', 17, NULL),
       (135, 'assert_type', '属性等于', 'attribute_equals', 18, NULL),
       (136, 'assert_type', '拥有类名', 'has_class', 19, NULL),
       (137, 'assert_type', '值等于', 'value_equals', 20, NULL),
       (138, 'assert_type', '值完全匹配', 'value_match', 21, NULL),
       (139, 'assert_type', '拥有 CSS 属性', 'has_css_property', 22, NULL),
       (140, 'assert_type', 'URL 等于', 'url_equals', 23, NULL),
       (141, 'assert_type', 'URL 完全匹配', 'url_match', 24, NULL),
       (142, 'assert_type', '标题等于', 'title_equals', 25, NULL),
       (143, 'assert_type', '标题包含', 'title_contains', 26, NULL),
       (144, 'assert_type', '元素数量等于', 'element_count_equals', 27, NULL),
       (145, 'assert_type', '元素数量大于', 'element_count_greater_than', 28, NULL),
       (146, 'assert_type', '元素数量检查', 'count', 29, NULL),
       (147, 'assert_type', 'Cookie 存在', 'cookie_exists', 30, NULL),
       (148, 'assert_type', 'Cookie 等于', 'cookie_equals', 31, NULL),
       (149, 'locator_type', 'Class Name 属性', 'className', 6, NULL),
       (150, 'locator_type', 'Tag Name 属性', 'tagName', 7, NULL),
       (151, 'locator_type', '链接文本', 'linkText', 8, NULL),
       (152, 'locator_type', '部分链接文本', 'partialLinkText', 9, NULL),
       (153, 'case_status', '已发布', 'published', 5, 'tag-blue');

-- 3.14 action_type 字典补充「登录获取令牌」
-- 165 action_type login 登录动作，供生成用例前置登录步骤使用
INSERT IGNORE INTO sys_dict_data(id, dict_type, dict_label, dict_value, sort_order, css_class, description)
VALUES (165, 'action_type', '登录获取令牌', 'login', 29, NULL, '调用目标系统登录接口获取令牌并写入浏览器本地存储');
