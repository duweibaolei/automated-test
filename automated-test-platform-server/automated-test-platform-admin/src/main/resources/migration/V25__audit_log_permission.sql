-- Flyway V25：审计日志读取权限（TD-329）
-- 审计日志包含操作人、客户端 IP、请求路径与失败原因，原口径为任意登录用户可读，
-- 存在横向信息泄露风险；本脚本补审计读取权限码并授予超级管理员角色

INSERT
    IGNORE
INTO sys_permission(id, permission_code, permission_name, resource_type, parent_id, sort_order, status)
VALUES (43, 'system:audit', '审计日志', 'menu', NULL, 7, 1),
       (44, 'system:audit:read', '审计日志查看', 'api', 43, 1, 1);

INSERT
    IGNORE
INTO sys_role_permission(id, role_id, permission_id)
VALUES (43, 1, 43),
       (44, 1, 44);
