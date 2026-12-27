-- Flyway V8.1：系统管理域初始化数据

-- 1.1 字典类型（credential_type、resource_type、env_status）
INSERT IGNORE INTO `sys_dict_type` (`id`, `dict_type`, `dict_name`, `description`, `status`, `created_by`, `is_delete`)
VALUES (22, 'credential_type', '仓库认证方式', 'Git仓库的认证方式', 1, NULL, 0),
       (23, 'resource_type', '权限资源类型', '系统权限的资源分类', 1, NULL, 0),
       (24, 'env_status', '环境状态', '测试环境的启用状态', 1, NULL, 0);

-- 1.2 字典数据
INSERT IGNORE INTO `sys_dict_data` (`id`, `dict_type`, `dict_label`, `dict_value`, `sort_order`, `css_class`,
                                    `description`, `status`, `created_by`, `is_delete`)
VALUES (84, 'credential_type', 'SSH 私钥', 'ssh_key', 1, NULL, NULL, 1, NULL, 0),
       (85, 'credential_type', '访问令牌', 'access_token', 2, NULL, NULL, 1, NULL, 0),
       (86, 'credential_type', '用户名密码', 'username_password', 3, NULL, NULL, 1, NULL, 0),
       (87, 'resource_type', '菜单', 'menu', 1, NULL, NULL, 1, NULL, 0),
       (88, 'resource_type', '按钮', 'button', 2, NULL, NULL, 1, NULL, 0),
       (89, 'resource_type', '接口', 'api', 3, NULL, NULL, 1, NULL, 0),
       (158, 'env_status', '启用', '1', 1, 'tag-green', NULL, 1, NULL, 0),
       (159, 'env_status', '禁用', '0', 2, 'tag-gray', NULL, 1, NULL, 0),
       (160, 'credential_type', '签名密钥对', 'signature_key', 4, NULL, NULL, 1, NULL, 0),
       (161, 'credential_type', '证书', 'certificate', 5, NULL, NULL, 1, NULL, 0),
       (162, 'credential_type', 'OAuth2 客户端凭据', 'oauth2_client', 6, NULL, NULL, 1, NULL, 0);

-- 1.3 权限
INSERT IGNORE INTO `sys_permission` (`id`, `permission_code`, `permission_name`, `resource_type`, `parent_id`,
                                     `sort_order`, `status`, `is_delete`)
VALUES (1, 'system:user', '用户管理', 'menu', NULL, 1, 1, 0),
       (2, 'system:user:read', '用户查看', 'api', 1, 1, 1, 0),
       (3, 'system:user:write', '用户维护', 'api', 1, 2, 1, 0),
       (4, 'system:role', '角色管理', 'menu', NULL, 2, 1, 0),
       (5, 'system:role:read', '角色查看', 'api', 4, 1, 1, 0),
       (6, 'system:role:write', '角色维护', 'api', 4, 2, 1, 0),
       (7, 'system:permission', '权限管理', 'menu', NULL, 3, 1, 0),
       (8, 'system:permission:read', '权限查看', 'api', 7, 1, 1, 0),
       (9, 'system:permission:write', '权限维护', 'api', 7, 2, 1, 0),
       (10, 'system:env', '环境管理', 'menu', NULL, 4, 1, 0),
       (11, 'system:env:read', '环境查看', 'api', 10, 1, 1, 0),
       (12, 'system:env:write', '环境维护', 'api', 10, 2, 1, 0),
       (13, 'system:dict', '字典管理', 'menu', NULL, 5, 1, 0),
       (14, 'system:dict:read', '字典查看', 'api', 13, 1, 1, 0),
       (15, 'system:dict:write', '字典维护', 'api', 13, 2, 1, 0),
       (16, 'system:repo', '仓库管理', 'menu', NULL, 6, 1, 0),
       (17, 'system:repo:read', '仓库查看', 'api', 16, 1, 1, 0),
       (18, 'system:repo:write', '仓库维护', 'api', 16, 2, 1, 0),
       (43, 'system:audit', '审计日志', 'menu', NULL, 7, 1, 0),
       (44, 'system:audit:read', '审计日志查看', 'api', 43, 1, 1, 0);

-- 1.4 角色
INSERT IGNORE INTO `sys_role` (`id`, `role_code`, `role_name`, `description`, `status`, `is_delete`)
VALUES (1, 'admin', '超级管理员', '拥有全部系统权限', 1, 0);

-- 1.5 角色权限关联
INSERT IGNORE INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `is_delete`)
VALUES (1, 1, 1, 0),
       (2, 1, 2, 0),
       (3, 1, 3, 0),
       (4, 1, 4, 0),
       (5, 1, 5, 0),
       (6, 1, 6, 0),
       (7, 1, 7, 0),
       (8, 1, 8, 0),
       (9, 1, 9, 0),
       (10, 1, 10, 0),
       (11, 1, 11, 0),
       (12, 1, 12, 0),
       (13, 1, 13, 0),
       (14, 1, 14, 0),
       (15, 1, 15, 0),
       (16, 1, 16, 0),
       (17, 1, 17, 0),
       (18, 1, 18, 0),
       (43, 1, 43, 0),
       (44, 1, 44, 0);

-- 1.6 系统用户（admin）
INSERT IGNORE INTO `sys_user` (`id`, `username`, `password`, `real_name`, `email`, `avatar`, `status`,
                               `last_login_time`, `is_delete`)
VALUES (1, 'admin', '$2a$10$zOKn4Xt11p3JQQ8.P9v9kOVX3wxo1klki7eEE469qgXCo11XioPd.', '系统管理员', 'admin@example.com',
        NULL, 1, NULL, 0);

-- 1.7 用户角色关联
INSERT IGNORE INTO `sys_user_role` (`id`, `user_id`, `role_id`, `is_delete`)
VALUES (1, 1, 1, 0);

-- 1.8 环境配置（dev，终态 base_url=http://localhost:5174）
INSERT IGNORE INTO `sys_environment` (`id`, `env_code`, `env_name`, `base_url`, `description`, `status`, `is_delete`)
VALUES (900000000000002001, 'dev', '人员报工系统本地环境', 'http://localhost:5174',
        '本地联调人员报工系统前端地址（Vite 开发服务），与 V8.2 登录配置配套', 1, 0);
