-- Flyway V34：修正本地人员报工系统环境地址（对应升级脚本 8.61）
--
-- 报工系统前端 Vite 开发服务运行在 http://localhost:5174，/api/login 请求由前端代理转发；
-- 将 V32 登记的 dev 环境 baseUrl 更新为可访问的前端地址，保证生成用例登录步骤可执行。

UPDATE sys_environment
SET base_url    = 'http://localhost:5174',
    description = '本地联调人员报工系统前端地址（Vite 开发服务），与 V30 登录配置配套',
    updated_at  = NOW()
WHERE id = 900000000000002001
  AND env_code = 'dev'
  AND is_delete = 0;
