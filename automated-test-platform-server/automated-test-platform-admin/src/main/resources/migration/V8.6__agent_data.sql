-- Flyway V8.6：智能体域初始化数据

-- 6.1 权限
INSERT IGNORE INTO `sys_permission` (`id`, `permission_code`, `permission_name`, `resource_type`, `parent_id`,
                                     `sort_order`, `status`, `is_delete`)
VALUES (28, 'test:agent:read', 'Agent 编排查看', 'api', NULL, 1, 1, 0),
       (29, 'test:agent:write', 'Agent 编排触发', 'api', NULL, 2, 1, 0),
       (30, 'test:conversation', 'Agent 会话历史', 'menu', NULL, 10, 1, 0),
       (31, 'test:conversation:read', '会话查看', 'api', 30, 1, 1, 0),
       (32, 'test:conversation:detail', '会话详情', 'button', 30, 2, 1, 0),
       (33, 'test:memory', 'Agent 记忆', 'menu', NULL, 11, 1, 0),
       (34, 'test:memory:read', '记忆查看', 'api', 33, 1, 1, 0),
       (35, 'test:memory:detail', '记忆详情', 'button', 33, 2, 1, 0);

-- 6.2 角色权限关联
INSERT IGNORE INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `is_delete`)
VALUES (28, 1, 28, 0),
       (29, 1, 29, 0),
       (30, 1, 30, 0),
       (31, 1, 31, 0),
       (32, 1, 32, 0),
       (33, 1, 33, 0),
       (34, 1, 34, 0),
       (35, 1, 35, 0);
