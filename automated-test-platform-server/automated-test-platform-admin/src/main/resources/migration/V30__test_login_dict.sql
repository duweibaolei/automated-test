-- Flyway V30：目标系统登录配置与测试账号字典（对应升级脚本 8.57）
--
-- 变更分析自动生成用例需要登录目标系统：登录接口路径、请求参数格式、令牌提取方式与
-- 前端令牌存储键统一由字典 test_login_config 配置，测试账号由字典 test_user 配置；
-- 平台只运行在测试环境，字典值允许以 JSON 原文明文保存账号密码。
-- dict_value 扩容到 512 以容纳 JSON 配置：uk_type_value 为 (dict_type, dict_value)，
-- utf8mb4 下 64*4 + 512*4 = 2304 字节，仍在 InnoDB 3072 字节索引长度上限内。
-- 可重复执行：MODIFY 幂等，INSERT IGNORE 按主键或唯一键冲突跳过

-- ================================================================
-- 字典值字段扩容以保存 JSON 配置
-- ================================================================
ALTER TABLE sys_dict_data
    MODIFY COLUMN dict_value VARCHAR(512) NOT NULL COMMENT '字典值（实际值，JSON 配置按原文保存）';

-- ================================================================
-- 字典类型：test_login_config、test_user
-- 主键使用 27、28，顺延现有最大字典类型主键 26
-- ================================================================
INSERT
    IGNORE
INTO sys_dict_type(id, dict_type, dict_name, description)
VALUES (27, 'test_login_config', '测试系统登录配置',
        '目标系统登录接口路径、请求参数格式、令牌提取与前端令牌存储键（JSON）'),
       (28, 'test_user', '测试账号', '目标系统测试账号与明文密码（JSON 格式）');

-- ================================================================
-- 字典数据：
-- 163 test_login_config 人员报工系统登录接口；
-- 164 test_user 管理员测试账号（测试账号与明文密码以字典 JSON 为准）；
-- 165 action_type login 登录动作，供生成用例前置登录步骤使用
-- ================================================================
INSERT
    IGNORE
INTO sys_dict_data(id, dict_type, dict_label, dict_value, sort_order, css_class, description)
VALUES (163, 'test_login_config', '报工系统登录接口',
        '{"loginPath":"/api/login","method":"POST","contentType":"application/json","requestFields":{"email":"{username}","employeeId":"{username}","password":"{password}"},"tokenHeader":"Authorization","tokenPrefix":"Bearer ","tokenJsonPath":"token","frontendTokenStorageKey":"token"}',
        1, NULL, '人员报工系统登录接口路径、请求参数模板与令牌提取配置'),
       (164, 'test_user', '管理员测试账号',
        '{"username":"4611210088","password":"sgepri.6186","role":"ROLE_ADMIN","displayName":"系统管理员"}', 1, NULL,
        '人员报工系统默认管理员测试账号（测试环境明文保存）'),
       (165, 'action_type', '登录获取令牌', 'login', 29, NULL, '调用目标系统登录接口获取令牌并写入浏览器本地存储');
