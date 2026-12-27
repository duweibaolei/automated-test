-- Flyway V9.5：质量报表域存量结构对齐

-- 5.1 报告管理权限码
INSERT INTO sys_permission(id, permission_code, permission_name, resource_type, parent_id, sort_order, status)
SELECT 25, 'test:report', '报告管理', 'menu', NULL, 9, 1
WHERE NOT EXISTS(SELECT 1 FROM sys_permission WHERE id = 25);
INSERT INTO sys_permission(id, permission_code, permission_name, resource_type, parent_id, sort_order, status)
SELECT 26, 'test:report:read', '报告查看', 'api', 25, 1, 1
WHERE NOT EXISTS(SELECT 1 FROM sys_permission WHERE id = 26);
INSERT INTO sys_role_permission(id, role_id, permission_id)
SELECT 25, 1, 25
FROM DUAL
WHERE NOT EXISTS(SELECT 1 FROM sys_role_permission WHERE id = 25);
INSERT INTO sys_role_permission(id, role_id, permission_id)
SELECT 26, 1, 26
FROM DUAL
WHERE NOT EXISTS(SELECT 1 FROM sys_role_permission WHERE id = 26);

-- 5.2 报告维护权限码（报告发布与手动结论）
INSERT INTO sys_permission(id, permission_code, permission_name, resource_type, parent_id, sort_order, status)
SELECT 27, 'test:report:write', '报告维护', 'api', 25, 2, 1
WHERE NOT EXISTS(SELECT 1 FROM sys_permission WHERE id = 27);
INSERT INTO sys_role_permission(id, role_id, permission_id)
SELECT 27, 1, 27
FROM DUAL
WHERE NOT EXISTS(SELECT 1 FROM sys_role_permission WHERE id = 27);

-- 5.3 quality_daily_stats：环境/浏览器维度
SET @stat_env_col_exists := (SELECT COUNT(*)
                             FROM information_schema.COLUMNS
                             WHERE TABLE_SCHEMA = DATABASE()
                               AND TABLE_NAME = 'quality_daily_stats'
                               AND COLUMN_NAME = 'env_id');
SET @ddl := IF(@stat_env_col_exists = 0,
               'ALTER TABLE quality_daily_stats ADD COLUMN env_id BIGINT NOT NULL DEFAULT 0 COMMENT ''执行环境ID，0-未指定'' AFTER stat_date',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
SET @stat_env_name_col_exists := (SELECT COUNT(*)
                                  FROM information_schema.COLUMNS
                                  WHERE TABLE_SCHEMA = DATABASE()
                                    AND TABLE_NAME = 'quality_daily_stats'
                                    AND COLUMN_NAME = 'env_name');
SET @ddl := IF(@stat_env_name_col_exists = 0,
               'ALTER TABLE quality_daily_stats ADD COLUMN env_name VARCHAR(128) DEFAULT NULL COMMENT ''执行环境名称快照'' AFTER env_id',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
SET @stat_browser_col_exists := (SELECT COUNT(*)
                                 FROM information_schema.COLUMNS
                                 WHERE TABLE_SCHEMA = DATABASE()
                                   AND TABLE_NAME = 'quality_daily_stats'
                                   AND COLUMN_NAME = 'browser_type');
SET @ddl := IF(@stat_browser_col_exists = 0,
               'ALTER TABLE quality_daily_stats ADD COLUMN browser_type VARCHAR(32) NOT NULL DEFAULT ''unknown'' COMMENT ''浏览器类型'' AFTER env_name',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
SET @old_stat_idx_exists := (SELECT COUNT(*)
                             FROM information_schema.STATISTICS
                             WHERE TABLE_SCHEMA = DATABASE()
                               AND TABLE_NAME = 'quality_daily_stats'
                               AND INDEX_NAME = 'uk_stat_date');
SET @ddl := IF(@old_stat_idx_exists > 0, 'ALTER TABLE quality_daily_stats DROP INDEX uk_stat_date', 'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
SET @stat_dim_idx_exists := (SELECT COUNT(*)
                             FROM information_schema.STATISTICS
                             WHERE TABLE_SCHEMA = DATABASE()
                               AND TABLE_NAME = 'quality_daily_stats'
                               AND INDEX_NAME = 'uk_stat_dimension');
SET @ddl := IF(@stat_dim_idx_exists = 0,
               'ALTER TABLE quality_daily_stats ADD UNIQUE KEY uk_stat_dimension (stat_date, env_id, browser_type)',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 5.4 链路分析 / 变更质量下钻统计表
CREATE TABLE IF NOT EXISTS `link_quality_stat`
(
    `id`              bigint        NOT NULL COMMENT '链路质量统计ID',
    `link_id`         bigint        NOT NULL COMMENT '链路ID',
    `link_no`         varchar(32)   NOT NULL COMMENT '链路编号快照',
    `link_name`       varchar(256)  NOT NULL COMMENT '链路名称快照',
    `report_id`       bigint        NOT NULL COMMENT '报告ID',
    `task_id`         bigint        NOT NULL COMMENT '任务ID',
    `executed_cases`  int           NOT NULL DEFAULT '0' COMMENT '执行用例数',
    `failed_cases`    int           NOT NULL DEFAULT '0' COMMENT '失败用例数',
    `pass_rate`       decimal(5, 2) NOT NULL DEFAULT '0.00' COMMENT '链路通过率(%)',
    `avg_duration_ms` bigint        NOT NULL DEFAULT '0' COMMENT '平均执行耗时（毫秒）',
    `stat_date`       date          NOT NULL COMMENT '统计日期',
    `is_delete`       tinyint       NOT NULL DEFAULT '0' COMMENT '逻辑删除：0-未删除、1-已删除',
    `created_at`      datetime      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`      datetime      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_link_report` (`link_id`, `report_id`),
    KEY `idx_report_id` (`report_id`),
    KEY `idx_link_id` (`link_id`),
    KEY `idx_is_delete` (`is_delete`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='链路质量统计';
CREATE TABLE IF NOT EXISTS `link_node_quality_stat`
(
    `id`              bigint        NOT NULL COMMENT '链路节点质量统计ID',
    `link_id`         bigint        NOT NULL COMMENT '链路ID',
    `link_node_id`    bigint        NOT NULL COMMENT '链路节点ID',
    `node_order`      int           NOT NULL COMMENT '节点顺序',
    `node_type`       varchar(32)   NOT NULL COMMENT '节点类型',
    `node_name`       varchar(256)  NOT NULL COMMENT '节点名称快照',
    `report_id`       bigint        NOT NULL COMMENT '报告ID',
    `executed_cases`  int           NOT NULL DEFAULT '0' COMMENT '执行用例数',
    `passed_cases`    int           NOT NULL DEFAULT '0' COMMENT '通过用例数',
    `failed_cases`    int           NOT NULL DEFAULT '0' COMMENT '失败用例数',
    `pass_rate`       decimal(5, 2) NOT NULL DEFAULT '0.00' COMMENT '节点通过率(%)',
    `avg_duration_ms` bigint        NOT NULL DEFAULT '0' COMMENT '平均执行耗时（毫秒）',
    `stat_date`       date          NOT NULL COMMENT '统计日期',
    `is_delete`       tinyint       NOT NULL DEFAULT '0' COMMENT '逻辑删除：0-未删除、1-已删除',
    `created_at`      datetime      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`      datetime      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_node_report` (`link_node_id`, `report_id`),
    KEY `idx_link_report` (`link_id`, `report_id`),
    KEY `idx_report_id` (`report_id`),
    KEY `idx_is_delete` (`is_delete`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='链路节点质量统计';
CREATE TABLE IF NOT EXISTS `change_case_quality_stat`
(
    `id`              bigint        NOT NULL COMMENT '变更用例质量统计ID',
    `analysis_id`     bigint        NOT NULL COMMENT '变更分析ID',
    `case_id`         bigint        NOT NULL COMMENT '用例ID',
    `case_no`         varchar(32)            DEFAULT NULL COMMENT '用例编号快照',
    `case_name`       varchar(256)           DEFAULT NULL COMMENT '用例名称快照',
    `report_id`       bigint                 DEFAULT NULL COMMENT '触发统计的报告ID',
    `execution_count` int           NOT NULL DEFAULT '0' COMMENT '执行次数',
    `passed_count`    int           NOT NULL DEFAULT '0' COMMENT '通过次数',
    `failed_count`    int           NOT NULL DEFAULT '0' COMMENT '失败次数',
    `pass_rate`       decimal(5, 2) NOT NULL DEFAULT '0.00' COMMENT '用例通过率(%)',
    `defect_count`    int           NOT NULL DEFAULT '0' COMMENT '关联缺陷数',
    `stat_date`       date          NOT NULL COMMENT '统计日期',
    `is_delete`       tinyint       NOT NULL DEFAULT '0' COMMENT '逻辑删除：0-未删除、1-已删除',
    `created_at`      datetime      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`      datetime      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_analysis_case` (`analysis_id`, `case_id`),
    KEY `idx_analysis_id` (`analysis_id`),
    KEY `idx_report_id` (`report_id`),
    KEY `idx_is_delete` (`is_delete`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='变更用例质量统计';

-- 5.5 test_report：代表执行记录与执行次数
SET @col_exists := (SELECT COUNT(*)
                    FROM information_schema.COLUMNS
                    WHERE TABLE_SCHEMA = DATABASE()
                      AND TABLE_NAME = 'test_report'
                      AND COLUMN_NAME = 'execution_id');
SET @ddl := IF(@col_exists = 0,
               'ALTER TABLE test_report ADD COLUMN execution_id BIGINT DEFAULT NULL COMMENT ''代表执行记录ID（该轮最后一条执行记录），报告唯一性按执行记录保证'' AFTER task_id',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
SET @col_exists := (SELECT COUNT(*)
                    FROM information_schema.COLUMNS
                    WHERE TABLE_SCHEMA = DATABASE()
                      AND TABLE_NAME = 'test_report'
                      AND COLUMN_NAME = 'attempt_no');
SET @ddl := IF(@col_exists = 0,
               'ALTER TABLE test_report ADD COLUMN attempt_no INT NOT NULL DEFAULT 1 COMMENT ''任务执行次数，同一任务重跑时递增'' AFTER execution_id',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 5.6 test_report：存量任务报告回填代表执行记录
UPDATE test_report r JOIN (SELECT task_id, MAX(id) AS execution_id
                           FROM task_execution
                           WHERE is_delete = 0
                           GROUP BY task_id) e ON e.task_id = r.task_id
SET r.execution_id=e.execution_id
WHERE r.report_type = 'task'
  AND r.execution_id IS NULL
  AND r.is_delete = 0;

-- 5.7 test_report：报告唯一性改为 execution_id 维度
SET @idx_exists := (SELECT COUNT(*)
                    FROM information_schema.STATISTICS
                    WHERE TABLE_SCHEMA = DATABASE()
                      AND TABLE_NAME = 'test_report'
                      AND INDEX_NAME = 'uk_task_id_active');
SET @ddl := IF(@idx_exists > 0, 'ALTER TABLE test_report DROP INDEX uk_task_id_active', 'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
SET @idx_exists := (SELECT COUNT(*)
                    FROM information_schema.STATISTICS
                    WHERE TABLE_SCHEMA = DATABASE()
                      AND TABLE_NAME = 'test_report'
                      AND INDEX_NAME = 'uk_execution_id_active');
SET @ddl := IF(@idx_exists = 0,
               'ALTER TABLE test_report ADD UNIQUE KEY uk_execution_id_active ((IF(is_delete=0, execution_id, NULL)))',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
SET @idx_exists := (SELECT COUNT(*)
                    FROM information_schema.STATISTICS
                    WHERE TABLE_SCHEMA = DATABASE()
                      AND TABLE_NAME = 'test_report'
                      AND INDEX_NAME = 'idx_task_attempt');
SET @ddl := IF(@idx_exists = 0, 'ALTER TABLE test_report ADD KEY idx_task_attempt (task_id, attempt_no)', 'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;


-- 5.8 defect_status / defect_severity 字典补齐
INSERT IGNORE INTO sys_dict_data(id, dict_type, dict_label, dict_value, sort_order, css_class)
VALUES (154, 'defect_status', '重新打开', 'reopened', 4, 'tag-red'),
       (155, 'defect_status', '延期处理', 'deferred', 5, 'tag-orange'),
       (156, 'defect_status', '不予处理', 'wont_fix', 6, 'tag-gray'),
       (157, 'defect_severity', '轻微', 'trivial', 4, 'tag-gray');
