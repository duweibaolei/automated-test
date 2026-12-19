# Vue 前端

> `automated-test-platform-web` 的环境变量、启动、路由、请求鉴权与验证命令。

---

## 1. 环境与配置

### 技术栈与运行时

- 工作目录为仓库根目录下的 `automated-test-platform-web`。
- 技术栈为 Vue `^3.5.13`、TypeScript `~5.6.3`、Vite `^6.0.5`、Ant Design Vue `^4.2.6`、Pinia `^2.3.0`、Vue Router `^4.5.0`、Axios `^1.7.9`、ECharts `6.1.0`。
- 本机参考环境为 Node `v24.11.1`、npm `11.6.2`。
- `package.json` 未声明 `engines`，Vite 6 建议使用 Node 20 及以上。

### 变量初始化

先按 [01-本机工具链](01-本机工具链.md) 初始化 `$Npm`。cmd 变量初始化如下（新 cmd 窗口先执行一次）：

```cmd
set "AtpDevRoot=G:\software\Development"
set "Npm=%AtpDevRoot%\node\nodejs\npm.cmd"
```

> 后续 cmd 命令默认在同一窗口执行过上述初始化，新开窗口需重新执行。

### 环境变量文件

- `.env` 中定义 `VITE_APP_TITLE`（`自动化测试平台`）、`VITE_API_BASE_URL`（`/api`）与 `VITE_REQUEST_TIMEOUT`（`30000` 毫秒）
- `.env.development` 中定义 `VITE_DEV_PORT`（`5173`）与 `VITE_PROXY_TARGET`（`http://localhost:8080`）
- `.env.production` 中 `VITE_API_BASE_URL` 仍为 `/api`（相对路径，由网关转发）

### 代理与类型声明

- 开发环境下 `/api` 由 Vite devServer 代理到 `VITE_PROXY_TARGET`
- 生产环境 `npm run build` 输出到 `dist/`，由 Nginx 或 K8s Ingress 把 `/api` 转发到 Java 后端，前端不感知后端主机。
- 环境变量类型声明位于 `src/env.d.ts`，新增变量必须同步声明。

---

## 2. 启动与访问

### 安装依赖

```powershell
cd automated-test-platform-web
& $Npm install
```

```cmd
cd /d automated-test-platform-web
call "%Npm%" install
```

### 开发启动

```powershell
& $Npm run dev
```

```cmd
call "%Npm%" run dev
```

- 访问 `http://localhost:5173`。
- 首次冷启动可能需要等待约 30 秒，以 Vite 输出本地地址与就绪提示为准。

### 代理连通性检查

需先启动 Java 后端，见 [04-JAVA 后端](04-JAVA%20后端.md)。

```powershell
Invoke-WebRequest -UseBasicParsing 'http://localhost:5173/api/health'
```

```cmd
curl.exe -s http://localhost:5173/api/health
```

返回 `code=200` 即表示代理链路正常，返回 502 / 500 时先检查 `VITE_PROXY_TARGET` 与后端 8080 是否就绪。

### 生产构建与预览

```powershell
& $Npm run build
& $Npm run preview
```

```cmd
call "%Npm%" run build
call "%Npm%" run preview
```

`build` 先执行 `vue-tsc --noEmit` 类型检查再打包，产物在 `dist/`。

---

## 3. 登录与路由

### 登录

- 登录接口为 `POST /api/open-actions`，请求体 `{"action":"auth.login","payload":{"username":"...","password":"..."}}`
- 初始账号见 [02-中间件](02-中间件.md) 第 3.3 节。

### 本地存储

本地存储使用三个键：

- `atp_access_token` 保存访问令牌
- `atp_current_user` 保存当前用户信息
- `atp_sidebar_collapsed` 保存侧边栏折叠状态。

### 路由表

以下括号内为路由名称。

- **`/login`**（`login`）：登录页，`requiresAuth: false`，已登录访问时重定向到 `/dashboard`。
- **`/dashboard`**（`dashboard`）：工作台，默认首页。
- **`/analysis`**（`analysis`）：代码变更分析。
- **`/testcases`**（`testcases`）：测试用例与业务链路管理。
- **`/tasks`**（`tasks`）：测试任务中心。
- **`/reports`**（`reports`）：质量报告中心。
- **`/agent/conversations`**（`agent-conversations`）：Agent 会话历史，需会话权限。
- **`/agent/memories`**（`agent-memories`）：Agent 记忆，需记忆权限。
- **`/system`**（`system`）：系统设置。
- **`/audit-logs`**（`audit-logs`）：审计日志，需 `system:audit:read` 权限。
- **`/:pathMatch(.*)*`**（`not-found`）：404 页面。

### 路由守卫

- 未登录访问 `requiresAuth: true` 页面时跳转 `/login` 并携带 `redirect` 查询参数
- 已登录访问 `/login` 时跳转 `/dashboard`。
- 已登录用户导航时加载权限：
  - 权限加载失败保持未加载状态并放行，由后端鉴权兜底
  - 权限不足时跳转 `/dashboard`。
  - 页面标题格式为 `<页面标题> · <VITE_APP_TITLE>`。

---

## 4. 请求与鉴权

统一请求封装位于 `src/api/request.ts`，业务代码不得另建 Axios 实例。其行为约定如下。

- **基础地址与超时**
  - 使用 `VITE_API_BASE_URL`（默认 `/api`）与 `VITE_REQUEST_TIMEOUT`（默认 30000 毫秒）。
- **统一鉴权头**
  - 请求拦截器注入 `Authorization: Bearer <token>`，不使用 Cookie 凭据。
- **统一响应解包**
  - 仅 `code === 200` 视为成功，返回 `data`，其余抛 `ApiError(code, message)`。
- **令牌刷新**
  - 业务认证码或 HTTP 401 时调用 `POST /api/open-actions` 的 `auth.refresh` 动作，并发请求共享同一次刷新，刷新成功后重放原请求。
- **会话失效**
  - 刷新失败或重放仍为认证失败时清理登录态并通知路由层跳转登录页
  - 刷新时的网络错误、超时等非认证错误保持登录态并抛出原错误。
- **统一动作入口**
  - 普通业务使用 `actionRequest<T>(action, payload)`，请求 `POST /api/atp/actions`
  - 文件下载使用 `actionDownload(action, payload)`。

---

## 5. 常用命令与验证

### 命令清单

- **`& $Npm run dev`**：启动开发服务器（5173）。
- **`& $Npm run type-check`**：`vue-tsc --noEmit` 类型检查。
- **`& $Npm run test`**：Vitest 单元测试（jsdom、globals）。
- **`& $Npm run build`**：类型检查 + 生产构建到 `dist/`。
- **`& $Npm run preview`**：预览构建产物。
- **`& $Npm run format` / `format:check`**：Prettier 格式化 / 校验。
- **`& $Npm run test:e2e`**：Playwright 页面回归。

### 执行注意事项

- `tsc --noEmit` 不检查 `.vue` 文件，改动 `.vue` 后必须执行 `type-check` 与定向 `test`。
- 本机 Vitest 若出现 worker 启动超时，可用 `vitest run <路径> --pool=threads --maxWorkers=1 --no-file-parallelism` 顺序执行。
- Playwright 配置位于 `playwright.config.ts`：
  - 使用系统 Chrome、端口 `4173`、自动拉起 `npm run dev -- --port 4173 --strictPort`