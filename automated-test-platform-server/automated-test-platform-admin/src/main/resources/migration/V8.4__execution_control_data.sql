-- Flyway V8.4：执行调度域初始化数据

-- 4.1 字典类型（trigger_source、task_status、execution_status、browser_type、node_status）
INSERT IGNORE INTO `sys_dict_type` (`id`, `dict_type`, `dict_name`, `description`, `status`, `created_by`, `is_delete`)
VALUES (1, 'trigger_source', '触发来源', '数据来源方式: 自动触发/手动触发/定时触发', 1, NULL, 0),
       (12, 'task_status', '任务状态', '测试任务的执行状态', 1, NULL, 0),
       (13, 'execution_status', '执行状态', '单条用例的执行结果', 1, NULL, 0),
       (14, 'browser_type', '浏览器类型', '执行环境使用的浏览器', 1, NULL, 0),
       (21, 'node_status', '执行节点状态', 'Playwright执行节点的状态', 1, NULL, 0);

-- 4.2 字典数据
INSERT IGNORE INTO `sys_dict_data` (`id`, `dict_type`, `dict_label`, `dict_value`, `sort_order`, `css_class`,
                                    `description`, `status`, `created_by`, `is_delete`)
VALUES (1, 'trigger_source', 'Webhook自动触发', 'auto', 1, 'tag-blue', NULL, 1, NULL, 0),
       (2, 'trigger_source', '手动触发', 'manual', 2, 'tag-green', NULL, 1, NULL, 0),
       (3, 'trigger_source', '定时触发', 'scheduled', 3, 'tag-orange', NULL, 1, NULL, 0),
       (46, 'task_status', '待执行', 'pending', 1, 'tag-gray', NULL, 1, NULL, 0),
       (47, 'task_status', '执行中', 'running', 2, 'tag-blue', NULL, 1, NULL, 0),
       (48, 'task_status', '已暂停', 'paused', 3, 'tag-orange', NULL, 1, NULL, 0),
       (49, 'task_status', '已完成', 'completed', 4, 'tag-green', NULL, 1, NULL, 0),
       (50, 'task_status', '失败', 'failed', 5, 'tag-red', NULL, 1, NULL, 0),
       (51, 'task_status', '已取消', 'cancelled', 6, 'tag-gray', NULL, 1, NULL, 0),
       (52, 'execution_status', '待执行', 'pending', 1, 'tag-gray', NULL, 1, NULL, 0),
       (53, 'execution_status', '执行中', 'running', 2, 'tag-blue', NULL, 1, NULL, 0),
       (54, 'execution_status', '通过', 'passed', 3, 'tag-green', NULL, 1, NULL, 0),
       (55, 'execution_status', '失败', 'failed', 4, 'tag-red', NULL, 1, NULL, 0),
       (56, 'execution_status', '跳过', 'skipped', 5, 'tag-gray', NULL, 1, NULL, 0),
       (57, 'execution_status', '错误', 'error', 6, 'tag-red', NULL, 1, NULL, 0),
       (58, 'browser_type', 'Chromium', 'chromium', 1, NULL, NULL, 1, NULL, 0),
       (60, 'browser_type', 'Firefox', 'firefox', 2, NULL, NULL, 1, NULL, 0),
       (61, 'browser_type', 'WebKit', 'webkit', 3, NULL, NULL, 1, NULL, 0),
       (81, 'node_status', '健康', 'healthy', 1, 'tag-green', NULL, 1, NULL, 0),
       (82, 'node_status', '离线', 'offline', 2, 'tag-red', NULL, 1, NULL, 0),
       (83, 'node_status', '繁忙', 'busy', 3, 'tag-orange', NULL, 1, NULL, 0);

-- 4.3 权限
INSERT IGNORE INTO `sys_permission` (`id`, `permission_code`, `permission_name`, `resource_type`, `parent_id`,
                                     `sort_order`, `status`, `is_delete`)
VALUES (22, 'test:task', '任务管理', 'menu', NULL, 8, 1, 0),
       (23, 'test:task:read', '任务查看', 'api', 22, 1, 1, 0),
       (24, 'test:task:write', '任务维护', 'api', 22, 2, 1, 0);

-- 4.4 角色权限关联
INSERT IGNORE INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `is_delete`)
VALUES (22, 1, 22, 0),
       (23, 1, 23, 0),
       (24, 1, 24, 0);

-- 4.5 执行节点弹性伸缩配置（单行 id=1）
INSERT IGNORE INTO `exec_scaling_config` (`id`, `min_instances`, `max_instances`)
VALUES (1, 1, 5);

-- 4.6 执行节点登记（按本机主机名 @@hostname 动态登记，可重复执行）
-- 节点启动后按心跳中的 node_name 匹配 exec_node 记录，未登记的节点心跳会被忽略；
-- 存在同名活动节点时更新配置并刷新心跳，不存在时按保留区段主键 900000000000001001 插入
UPDATE exec_node
SET node_host      = '127.0.0.1',
    node_port      = 4444,
    browser_types  = 'chromium',
    max_concurrent = 2,
    status         = 'healthy',
    last_heartbeat = CURRENT_TIMESTAMP,
    updated_at     = CURRENT_TIMESTAMP
WHERE node_name = @@hostname
  AND is_delete = 0;

INSERT INTO exec_node (id, node_name, node_host, node_port, browser_types, max_concurrent, status, last_heartbeat,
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
WHERE NOT EXISTS (SELECT 1 FROM exec_node WHERE node_name = @@hostname AND is_delete = 0);
