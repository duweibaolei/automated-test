-- Flyway V8.2：代码分析域初始化数据

-- 2.1 字典类型（risk_level、analysis_status、scope_type、test_login_config、test_user）
INSERT IGNORE INTO `sys_dict_type` (`id`, `dict_type`, `dict_name`, `description`, `status`, `created_by`, `is_delete`)
VALUES (3, 'risk_level', '风险等级', 'AI或手动评定的变更风险等级', 1, NULL, 0),
       (4, 'analysis_status', '分析状态', '变更分析的执行状态', 1, NULL, 0),
       (10, 'scope_type', '影响范围类型', '变更影响范围的分类', 1, NULL, 0),
       (27, 'test_login_config', '测试系统登录配置', '目标系统登录接口路径、请求参数格式、令牌提取与前端令牌存储键（JSON）',
        1, NULL, 0),
       (28, 'test_user', '测试账号', '目标系统测试账号与明文密码（JSON 格式）', 1, NULL, 0);

-- 2.2 字典数据
INSERT IGNORE INTO `sys_dict_data` (`id`, `dict_type`, `dict_label`, `dict_value`, `sort_order`, `css_class`,
                                    `description`, `status`, `created_by`, `is_delete`)
VALUES (7, 'risk_level', '高风险', 'high', 1, 'tag-red', NULL, 1, NULL, 0),
       (8, 'risk_level', '中风险', 'medium', 2, 'tag-orange', NULL, 1, NULL, 0),
       (9, 'risk_level', '低风险', 'low', 3, 'tag-green', NULL, 1, NULL, 0),
       (10, 'analysis_status', '分析中', 'running', 2, 'tag-blue', NULL, 1, NULL, 0),
       (11, 'analysis_status', '已完成', 'completed', 3, 'tag-green', NULL, 1, NULL, 0),
       (12, 'analysis_status', '失败', 'failed', 4, 'tag-red', NULL, 1, NULL, 0),
       (38, 'scope_type', '前端页面', 'frontend_page', 1, NULL, NULL, 1, NULL, 0),
       (39, 'scope_type', '前端组件', 'frontend_component', 2, NULL, NULL, 1, NULL, 0),
       (40, 'scope_type', '后端接口', 'backend_api', 3, NULL, NULL, 1, NULL, 0),
       (41, 'scope_type', '后端服务', 'backend_service', 4, NULL, NULL, 1, NULL, 0),
       (42, 'scope_type', '数据库表', 'database_table', 5, NULL, NULL, 1, NULL, 0),
       (102, 'analysis_status', '待执行', 'pending', 1, 'tag-gray', NULL, 1, NULL, 0),
       (163, 'test_login_config', '报工系统登录接口',
        '{\"loginPath\":\"/api/login\",\"method\":\"POST\",\"contentType\":\"application/json\",\"requestFields\":{\"email\":\"{username}\",\"employeeId\":\"{username}\",\"password\":\"{password}\"},\"tokenHeader\":\"Authorization\",\"tokenPrefix\":\"Bearer \",\"tokenJsonPath\":\"token\",\"frontendTokenStorageKey\":\"token\"}',
        1, NULL, '人员报工系统登录接口路径、请求参数模板与令牌提取配置', 1, NULL, 0),
       (164, 'test_user', '管理员测试账号',
        '{\"username\":\"4611210088\",\"password\":\"sgepri.6186\",\"role\":\"ROLE_ADMIN\",\"displayName\":\"系统管理员\"}',
        1, NULL, '人员报工系统默认管理员测试账号（测试环境明文保存）', 1, NULL, 0);

-- 2.3 权限
INSERT IGNORE INTO `sys_permission` (`id`, `permission_code`, `permission_name`, `resource_type`, `parent_id`,
                                     `sort_order`, `status`, `is_delete`)
VALUES (40, 'test:analysis', '变更分析', 'menu', NULL, 13, 1, 0),
       (41, 'test:analysis:read', '变更分析查看', 'api', 40, 1, 1, 0),
       (42, 'test:analysis:write', '变更分析维护', 'api', 40, 2, 1, 0);

-- 2.4 角色权限关联
INSERT IGNORE INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `is_delete`)
VALUES (40, 1, 40, 0),
       (41, 1, 41, 0),
       (42, 1, 42, 0);
