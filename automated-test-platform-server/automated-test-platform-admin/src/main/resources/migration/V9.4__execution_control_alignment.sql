-- Flyway V9.4：执行调度域存量结构对齐

-- 4.1 任务管理权限码
INSERT INTO sys_permission(id, permission_code, permission_name, resource_type, parent_id, sort_order, status)
SELECT 22, 'test:task', '任务管理', 'menu', NULL, 8, 1
WHERE NOT EXISTS(SELECT 1 FROM sys_permission WHERE id = 22);
INSERT INTO sys_permission(id, permission_code, permission_name, resource_type, parent_id, sort_order, status)
SELECT 23, 'test:task:read', '任务查看', 'api', 22, 1, 1
WHERE NOT EXISTS(SELECT 1 FROM sys_permission WHERE id = 23);
INSERT INTO sys_permission(id, permission_code, permission_name, resource_type, parent_id, sort_order, status)
SELECT 24, 'test:task:write', '任务维护', 'api', 22, 2, 1
WHERE NOT EXISTS(SELECT 1 FROM sys_permission WHERE id = 24);
INSERT INTO sys_role_permission(id, role_id, permission_id)
SELECT 22, 1, 22
FROM DUAL
WHERE NOT EXISTS(SELECT 1 FROM sys_role_permission WHERE id = 22);
INSERT INTO sys_role_permission(id, role_id, permission_id)
SELECT 23, 1, 23
FROM DUAL
WHERE NOT EXISTS(SELECT 1 FROM sys_role_permission WHERE id = 23);
INSERT INTO sys_role_permission(id, role_id, permission_id)
SELECT 24, 1, 24
FROM DUAL
WHERE NOT EXISTS(SELECT 1 FROM sys_role_permission WHERE id = 24);

-- 4.2 test_task：执行次数
SET @col_exists := (SELECT COUNT(*)
                    FROM information_schema.COLUMNS
                    WHERE TABLE_SCHEMA = DATABASE()
                      AND TABLE_NAME = 'test_task'
                      AND COLUMN_NAME = 'attempt_no');
SET @ddl := IF(@col_exists = 0,
               'ALTER TABLE test_task ADD COLUMN attempt_no INT NOT NULL DEFAULT 1 COMMENT ''执行次数（同一任务重跑时递增）'' AFTER retry_count',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 4.3 task_execution：执行次数与 (task_id, attempt_no) 索引
SET @col_exists := (SELECT COUNT(*)
                    FROM information_schema.COLUMNS
                    WHERE TABLE_SCHEMA = DATABASE()
                      AND TABLE_NAME = 'task_execution'
                      AND COLUMN_NAME = 'attempt_no');
SET @ddl := IF(@col_exists = 0,
               'ALTER TABLE task_execution ADD COLUMN attempt_no INT NOT NULL DEFAULT 1 COMMENT ''任务执行次数（与所属任务一致）'' AFTER retry_index',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
SET @idx_exists := (SELECT COUNT(*)
                    FROM information_schema.STATISTICS
                    WHERE TABLE_SCHEMA = DATABASE()
                      AND TABLE_NAME = 'task_execution'
                      AND INDEX_NAME = 'idx_task_attempt');
SET @ddl :=
        IF(@idx_exists = 0, 'ALTER TABLE task_execution ADD KEY idx_task_attempt (task_id, attempt_no)', 'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 4.4 test_task：任务级失败原因
SET @failure_col_exists := (SELECT COUNT(*)
                            FROM information_schema.COLUMNS
                            WHERE TABLE_SCHEMA = DATABASE()
                              AND TABLE_NAME = 'test_task'
                              AND COLUMN_NAME = 'failure_reason');
SET @ddl := IF(@failure_col_exists = 0,
               'ALTER TABLE test_task ADD COLUMN failure_reason VARCHAR(512) DEFAULT NULL COMMENT ''任务级失败原因（如派发失败/节点全部离线）'' AFTER duration_ms',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 4.5 test_task：定时任务下次触发时间
SET @next_fire_col_exists := (SELECT COUNT(*)
                              FROM information_schema.COLUMNS
                              WHERE TABLE_SCHEMA = DATABASE()
                                AND TABLE_NAME = 'test_task'
                                AND COLUMN_NAME = 'next_fire_time');
SET @ddl := IF(@next_fire_col_exists = 0,
               'ALTER TABLE test_task ADD COLUMN next_fire_time DATETIME DEFAULT NULL COMMENT ''下次触发时间（定时模板），多实例原子抢占用'' AFTER schedule_cron',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 4.6 test_task：定时任务启停开关
SET @enabled_col_exists := (SELECT COUNT(*)
                            FROM information_schema.COLUMNS
                            WHERE TABLE_SCHEMA = DATABASE()
                              AND TABLE_NAME = 'test_task'
                              AND COLUMN_NAME = 'enabled');
SET @ddl := IF(@enabled_col_exists = 0,
               'ALTER TABLE test_task ADD COLUMN enabled TINYINT NOT NULL DEFAULT 1 COMMENT ''是否启用：1-启用、0-停用'' AFTER next_fire_time',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 4.7 执行节点弹性伸缩配置
CREATE TABLE IF NOT EXISTS `exec_scaling_config`
(
    `id`            bigint NOT NULL COMMENT '配置ID（固定为1）',
    `min_instances` int    NOT NULL DEFAULT '1' COMMENT '最小实例数',
    `max_instances` int    NOT NULL DEFAULT '5' COMMENT '最大实例数',
    `updated_at`    datetime        DEFAULT NULL COMMENT '更新时间',
    PRIMARY KEY (`id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='执行节点弹性伸缩配置';
INSERT INTO exec_scaling_config(id, min_instances, max_instances, updated_at)
SELECT 1, 1, 5, NOW()
FROM DUAL
WHERE NOT EXISTS(SELECT 1 FROM exec_scaling_config WHERE id = 1);

-- 4.8 单步调试会话表
CREATE TABLE IF NOT EXISTS `debug_session`
(
    `id`                 bigint      NOT NULL AUTO_INCREMENT COMMENT '调试会话ID',
    `execution_id`       bigint      NOT NULL COMMENT '来源执行记录ID',
    `task_id`            bigint               DEFAULT NULL COMMENT '任务ID',
    `case_id`            bigint      NOT NULL COMMENT '用例ID',
    `case_name`          varchar(255)         DEFAULT NULL COMMENT '用例名称',
    `node_id`            bigint      NOT NULL COMMENT '执行节点ID',
    `status`             varchar(16) NOT NULL COMMENT '状态：CREATED/RUNNING/PAUSED/COMPLETED/STOPPED/FAILED/EXPIRED',
    `current_step_order` int                  DEFAULT '0' COMMENT '当前步骤序号',
    `total_steps`        int         NOT NULL DEFAULT '0' COMMENT '步骤总数',
    `current_screenshot` mediumtext COMMENT '当前步骤截图(Base64)',
    `last_event_at`      datetime             DEFAULT NULL COMMENT '最后事件时间',
    `expires_at`         datetime             DEFAULT NULL COMMENT '硬过期时间',
    `created_by`         bigint               DEFAULT NULL COMMENT '创建人',
    `is_delete`          tinyint     NOT NULL DEFAULT '0' COMMENT '逻辑删除：0-未删除、1-已删除',
    `created_at`         datetime    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`         datetime    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_execution_id` (`execution_id`),
    KEY `idx_status_last_event` (`status`, `last_event_at`),
    KEY `idx_is_delete` (`is_delete`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='单步调试会话';

-- 4.9 debug_session：逻辑删除列
SET @is_delete_col_exists := (SELECT COUNT(*)
                              FROM information_schema.COLUMNS
                              WHERE TABLE_SCHEMA = DATABASE()
                                AND TABLE_NAME = 'debug_session'
                                AND COLUMN_NAME = 'is_delete');
SET @ddl := IF(@is_delete_col_exists = 0,
               'ALTER TABLE debug_session ADD COLUMN is_delete TINYINT NOT NULL DEFAULT 0 COMMENT ''逻辑删除：0-未删除、1-已删除'' AFTER created_by',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
SET @idx_exists := (SELECT COUNT(*)
                    FROM information_schema.STATISTICS
                    WHERE TABLE_SCHEMA = DATABASE()
                      AND TABLE_NAME = 'debug_session'
                      AND INDEX_NAME = 'idx_is_delete');
SET @ddl := IF(@idx_exists = 0, 'ALTER TABLE debug_session ADD KEY idx_is_delete (is_delete)', 'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 4.10 execution_step_result：执行步骤定位描述扩容
-- 节点回传完整定位描述 primary/backup:类型:值，page_element 的定位值最长 512 字符；
-- 原 VARCHAR(32) 写入长定位符时报 Data too long，导致结果受理事务回滚，扩容到 600。
ALTER TABLE execution_step_result
    MODIFY COLUMN locator_used VARCHAR(600) DEFAULT NULL COMMENT '使用的定位描述: primary/backup:定位类型:定位值';

-- 4.11 execution_result_failure：执行结果受理失败记录
-- 结果消息进入死信时记录一条元数据，供排查与后续重放使用；
-- 只保存失败摘要与异常类名，不保存原始报文，避免大报文进入业务库
CREATE TABLE IF NOT EXISTS `execution_result_failure`
(
    `id`            bigint      NOT NULL COMMENT '主键ID',
    `execution_id`  bigint               DEFAULT NULL COMMENT '执行记录ID，报文无法解析或缺失时为空',
    `event_id`      varchar(64) NOT NULL COMMENT '消息事件ID，取消息ID，缺失时由消费端生成',
    `error_class`   varchar(255)         DEFAULT NULL COMMENT '失败异常的类名',
    `error_summary` varchar(1000)        DEFAULT NULL COMMENT '失败摘要，超长截断',
    `attempt`       int         NOT NULL DEFAULT '1' COMMENT '本消息已投递次数，首投为1',
    `is_delete`     tinyint     NOT NULL DEFAULT '0' COMMENT '逻辑删除：0-未删除、1-已删除',
    `created_at`    datetime    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`    datetime    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_is_delete` (`is_delete`),
    KEY `idx_execution_id` (`execution_id`),
    KEY `idx_event_id` (`event_id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='执行结果受理失败记录';

-- 4.12 执行节点登记
-- 节点启动后按心跳中的 node_name 匹配 exec_node 记录，未预先登记的节点心跳会被忽略且不会被派发任务；
-- 按本机主机名登记默认执行节点，与节点未设置 EXEC_NODE_ID 时的默认值一致；
-- 自定义 EXEC_NODE_ID 时需在节点管理页面另行登记同名记录；
-- 存在同名活动节点时更新配置并刷新心跳
UPDATE exec_node
SET node_host='127.0.0.1',
    node_port=4444,
    browser_types='chromium',
    max_concurrent=2,
    status='healthy',
    last_heartbeat=CURRENT_TIMESTAMP,
    updated_at=CURRENT_TIMESTAMP
WHERE node_name = @@hostname
  AND is_delete = 0;
-- 不存在同名活动节点时按保留区段主键插入
-- 主键使用保留区段 900000000000001001，避免与雪花 ID 冲突
INSERT INTO exec_node(id, node_name, node_host, node_port, browser_types, max_concurrent, status, last_heartbeat,
                      is_delete)
SELECT 900000000000001001,
       @@hostname,
       '127.0.0.1',
       4444,
       'chromium',
       2,
       'healthy',
       CURRENT_TIMESTAMP,
       0
FROM DUAL
WHERE NOT EXISTS(SELECT 1 FROM exec_node WHERE node_name = @@hostname AND is_delete = 0);

-- 4.13 browser_type 字典对齐
UPDATE sys_dict_data
SET sort_order=1
WHERE id = 58
  AND dict_type = 'browser_type';
UPDATE sys_dict_data
SET sort_order=2
WHERE id = 60
  AND dict_type = 'browser_type';
UPDATE sys_dict_data
SET sort_order=3
WHERE id = 61
  AND dict_type = 'browser_type';
DELETE
FROM sys_dict_data
WHERE dict_type = 'browser_type'
  AND id IN (59, 62);
