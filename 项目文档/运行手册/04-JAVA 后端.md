# Java 后端

> `automated-test-platform-server` 的模块结构、构建、启动、配置、执行管控参数与健康检查。

---

## 1. 技术栈与模块结构

### 技术栈

- 后端基于 JDK 21 与 Spring Boot 4.1.3
- ORM 使用 MyBatis-Plus 3.5.16
- 接口文档由 SpringDoc OpenAPI 3.0.2 提供
- 鉴权采用 JJWT 0.12.6 配合 Spring Security
- 对象映射使用 MapStruct 1.6.3，包名根为 `com.dwl`。

### Maven 模块

**父 POM**：`automated-test-platform-server/pom.xml`，模块按 reactor 构建顺序如下：

```text
automated-test-platform-common         基础：R/PageResult/ErrorCode/DDD 基类/枚举/异常/工具/常量/配置属性
automated-test-platform-security       横切：JWT、登录令牌缓存、安全配置（依赖 common）
automated-test-platform-grpc-client    C 引擎 gRPC 客户端
automated-test-platform-ai-client      Python AI 服务 HTTP 客户端
automated-test-platform-model          领域：聚合根/实体/值对象/领域事件/仓储接口
automated-test-platform-dao            基础设施：Mapper/仓储实现/ACL/加解密
automated-test-platform-service        应用：ApplicationService/Command/Query Handler/DTO/VO
automated-test-platform-mq             消息：RabbitMQ 配置、领域事件与执行集成消息
automated-test-platform-web            接口：统一动作入口、动作提供器与业务域 Controller
automated-test-platform-admin          启动聚合：web + mq + Actuator + Flyway + dotenv，唯一启动模块
```

### 依赖链路

```text
common ──▶ model ──▶ dao ──▶ service ──▶ web ──▶ admin
security（依赖 common）由 web / service / mq 使用
grpc-client / ai-client / mq 旁支，依赖 common + model
admin 聚合 web + mq + Actuator + Flyway + dotenv + MySQL 驱动
```

> Maven 按 reactor 顺序自动处理依赖，不需要手工按模块逐个构建。

---

## 2. 前置依赖与构建

### 前置依赖

启动前需要以下中间件与服务，安装、启动与变量说明见 [02-中间件](02-中间件.md)。

- **MySQL 8.4**（默认 `localhost:3306`，必需）：
  - 数据库名默认 `self-delta-test`，首次启动由 Flyway 自动迁移。
- **Redis**（默认 `localhost:6379`，必需）：
  - 登录令牌缓存、执行节点运行时与执行日志缓存。
- **RabbitMQ**（默认 `localhost:5672`，必需）：
  - 领域事件、执行指令与结果消息。
- **C 计算引擎**（默认 `localhost:9090`，可选）：
  - 未启用或不可用时回落本地启发式。
- **Python AI 服务**（默认 `http://localhost:8000`，可选）：
  - 未启用时调用方收到禁用异常；不可用时 AI 摘要标记不可用、Agent/知识库调用失败。

### 变量初始化

- 先按 [01-本机工具链](01-本机工具链.md) 初始化 `$Mvn`、`$MavenSettings`、`$JavaHome`
- **工作目录**为 `automated-test-platform-server`。

cmd 变量初始化（新 cmd 窗口先执行一次）：

```cmd
set "AtpDevRoot=G:\software\Development"
set "Mvn=%AtpDevRoot%\apache-maven\bin\mvn.cmd"
set "MavenSettings=%AtpDevRoot%\apache-maven\conf\BeingDeveloped\settings-delta-test.xml"
set "JavaHome=%AtpDevRoot%\JAVA-JDK\JAVA21"
```

> 后续 cmd 命令默认在同一窗口执行过上述初始化；新开窗口需重新执行。

### 全量构建

PowerShell：

```powershell
cd automated-test-platform-server
$env:JAVA_HOME = $JavaHome
& $Mvn -s $MavenSettings clean install -DskipTests
```

cmd：

```cmd
cd /d automated-test-platform-server
set "JAVA_HOME=%JavaHome%"
call "%Mvn%" -s "%MavenSettings%" clean install -DskipTests
```

**重要**：
- 首次构建、拉取新依赖或跨模块修改后，先执行全量 `clean install -DskipTests`，避免 `spring-boot:run` 使用本地仓库中的旧模块产物。
- 不要在全量 `install` 之前只跑 `-pl automated-test-platform-admin`，否则访问新增接口时报 `NoClassDefFoundError: ...Command$...Builder`。

### 可执行 jar

- `automated-test-platform-admin/pom.xml` 已显式声明 `spring-boot-maven-plugin` 的 `repackage` goal
- 打包后 `target/` 生成两个文件：`automated-test-platform-admin-1.0.0-SNAPSHOT.jar` 是可执行 jar
- MANIFEST 含 `Main-Class` 与 `Start-Class`，可直接 `java -jar` 启动
- `automated-test-platform-admin-1.0.0-SNAPSHOT.jar.original` 是原始普通 jar，不含依赖与 Loader。

```powershell
& $Mvn -s $MavenSettings -pl automated-test-platform-admin -am -DskipTests package
```

```cmd
call "%Mvn%" -s "%MavenSettings%" -pl automated-test-platform-admin -am -DskipTests package
```

---

## 3. 启动

**工作目录**：`automated-test-platform-server`

### 必需环境变量

```powershell
$env:JAVA_HOME = $JavaHome
$env:SPRING_PROFILES_ACTIVE = 'dev'
$env:MYSQL_DB = 'self-delta-test'
$env:MYSQL_USER = 'root'
$env:MYSQL_PASSWORD = ''
$env:SECURITY_JWT_SECRET = '<至少 32 字节的随机字符串>'
$env:EXEC_NODE_TOKEN = '<执行节点上传共享令牌>'
```

```cmd
set "JAVA_HOME=%JavaHome%"
set "SPRING_PROFILES_ACTIVE=dev"
set "MYSQL_DB=self-delta-test"
set "MYSQL_USER=root"
set "MYSQL_PASSWORD="
set "SECURITY_JWT_SECRET=<至少 32 字节的随机字符串>"
set "EXEC_NODE_TOKEN=<执行节点上传共享令牌>"
```

- 其中 `SECURITY_JWT_SECRET` 留空或不足 32 字节时启动失败
- `EXEC_NODE_TOKEN` 留空、为空白或等于公开默认值 `atp-exec-node-dev` 时启动失败，且需与执行节点的 `EXEC_NODE_TOKEN` 一致。

### 启动方式

#### 方式一：Maven spring-boot:run

```powershell
& $Mvn -s $MavenSettings -pl automated-test-platform-admin spring-boot:run
```

```cmd
call "%Mvn%" -s "%MavenSettings%" -pl automated-test-platform-admin spring-boot:run
```

#### 方式二：java -jar 可执行 jar

```powershell
java -jar automated-test-platform-admin\target\automated-test-platform-admin-1.0.0-SNAPSHOT.jar
```

```cmd
java -jar automated-test-platform-admin\target\automated-test-platform-admin-1.0.0-SNAPSHOT.jar
```

#### 方式三：IDE 启动

直接运行 `com.dwl.AutomatedTestPlatformApplication`。

### `.env` 加载规则

- 启动类 `loadDotenvIfExists()` 在 Spring 启动前按以下候选目录顺序查找 `.env`（相对当前工作目录），找到后加载到系统属性：
  - 先查 `automated-test-platform-server/automated-test-platform-admin/src`
  - 其次 `automated-test-platform-server/automated-test-platform-admin`
  - 再次 `automated-test-platform-server`，最后 `.`。
- 仓库现有 `.env` 位于 `automated-test-platform-admin/src/.env`
  - 从仓库根目录启动时可命中第一项。
  - `spring-boot:run` 与 `java -jar` 的工作目录不同
  - 若 `.env` 未生效，请把 `.env` 放到对应工作目录，或直接通过环境变量注入。

### 启动日志与注意事项

**启动成功日志关键行**：

```text
The following 1 profile is active: "dev"
Tomcat started on port 8080 (http) with context path '/'
Created new connection: ... amqp://guest@127.0.0.1:5672/
Started AutomatedTestPlatformApplication in 8.007 seconds
```

**注意事项**：
- 本机 I/O 较慢时，启动可能从 8 秒拉长到 50 秒以上
- 以 `Tomcat started on port 8080` 为准，不要过早判定失败
- `mybatis-plus.configuration.log-impl` 由 `MYBATIS_LOG_IMPL` 控制，dev 的 `.env` 默认 `StdOutImpl` 会打印 SQL 与参数
- 生产环境在对应 `.env` 中设为 `NoLoggingImpl` 关闭，并由 `ProdExposureValidator` 强制校验。

---

## 4. Profile 与配置加载

### 环境差异管理

- `application.yml` 与 `config/*.yml` 只保留全局固定默认值和环境变量占位符。
- 不同环境的差异全部由各自独立的 `.env` 文件提供：本机 `dev` 使用 `automated-test-platform-server/automated-test-platform-admin/src/.env`；`prod` 使用对应环境的 `.env`，其中 `SPRING_PROFILES_ACTIVE=prod` 仅用于启用 `ProdExposureValidator` 等按 profile 装配的组件。
- `prod` 主机名为 `*-svc.deltatest-prod`，本机不可用。

### 配置加载顺序

```text
.env（启动类 dotenv-java 注入系统属性；application.yml 另声明 optional:file:.env）
  ↓
application.yml（server.port=8080、application、profile、config.import）
  ↓ spring.config.import
config/datasource.yml、redis.yml、rabbitmq.yml、mq.yml、grpc.yml、ai.yml、jwt.yml、cors.yml、crypto.yml、
execution.yml、git-polling.yml、quality.yml、web.yml、mybatis.yml、logging.yml
```

### 全局配置

- `server.port=8080`
- `server.servlet.context-path=/`
- `spring.config.import` 中 `.env` 为 `optional:file:.env`，实际键值注入由启动类 dotenv 加载完成。
- 其余基础配置按领域拆分在 `config/*.yml`：
  - `config/web.yml`：multipart、Jackson 日期格式 `yyyy-MM-dd HH:mm:ss`、时区 `Asia/Shanghai`、序列化 `non_null`、开放动作报文上限、springdoc 与 Actuator
  - `config/mybatis.yml`：MyBatis-Plus 逻辑删除与 `assign_id`、SQL 日志实现
  - `config/logging.yml`：日志级别
  - `config/execution.yml`：执行管控、超时回收、执行日志与产物
  - `config/mq.yml`：执行结果受理重试、领域事件补发与死信重投
  - `config/git-polling.yml`：Git 仓库轮询兜底
  - `config/quality.yml`：质量日统计重算
  - `config/crypto.yml`：环境变量加密密钥
  - `config/jwt.yml`：`security.jwt.*` 与 `security.login-token.*`

### 环境差异变量

以下配置在 `.env` 中按环境填写，未配置时取 `config/*.yml` 中的默认值：

- 中间件与外部服务：`MYSQL_*`、`REDIS_*`、`RABBITMQ_*`、`GRPC_ENGINE_*`、`GRPC_USE_TLS`、`GRPC_TRUST_CERT_PATH`、`AI_SERVICE_*`
- 日志与 SQL 打印：`LOG_LEVEL_ROOT`、`LOG_LEVEL_APP`、`LOG_LEVEL_MYBATIS`、`MYBATIS_LOG_IMPL`
- 接口文档与 Actuator：`SPRINGDOC_API_DOCS_ENABLED`、`SPRINGDOC_SWAGGER_UI_ENABLED`、`MANAGEMENT_ENDPOINTS_INCLUDE`、`MANAGEMENT_HEALTH_SHOW_DETAILS`

### prod 暴露面校验

- `ProdExposureValidator` 在 `SPRING_PROFILES_ACTIVE=prod` 时要求以下各项全部关闭，任一未关闭则启动失败，对应值应在生产 `.env` 中设置：
  - `SPRINGDOC_API_DOCS_ENABLED=false` 且 `SPRINGDOC_SWAGGER_UI_ENABLED=false`
  - `MANAGEMENT_ENDPOINTS_INCLUDE` 不得包含 `metrics` 或 `prometheus`，仅保留 `health`
  - `MANAGEMENT_HEALTH_SHOW_DETAILS` 不得为 `always`（设为 `never`）
  - `MYBATIS_LOG_IMPL` 不得包含 `stdout`（设为 `org.apache.ibatis.logging.nologging.NoLoggingImpl`）

---

## 5. 环境变量

中间件变量（`MYSQL_*`、`REDIS_*`、`RABBITMQ_*`）统一在 [02-中间件](02-中间件.md) 维护。

### 5.1 服务与安全

#### Profile 与版本

- **`SPRING_PROFILES_ACTIVE`**（默认 `dev`）：激活 profile。
- **`APPLICATION_VERSION`**（默认 `1.0.0-SNAPSHOT`）：健康检查返回的版本号。

#### 令牌与密钥

- **`SECURITY_JWT_SECRET`**（必填，无默认值）：JWT 签名密钥，至少 32 字节；留空或不足时启动失败。
- **`JWT_TTL_HOURS`**（默认 `24`）：JWT 令牌有效期（小时）。
- **`LOGIN_TOKEN_TTL_HOURS`**（默认 `8`）：登录令牌 Redis 有效期（小时），对应 `config/jwt.yml` 的 `security.login-token.ttl-hours`。

#### 报文上限与环境变量加密

- **`OPEN_ACTION_MAX_RAW_BODY_BYTES`**（默认 `1048576`）：
  - 开放动作原始报文上限（1 MiB），超出返回 413
  - 需与网关 `client_max_body_size` 一并配置。
- **`ATP_ENV_VAR_KEY`**（默认 空）：
  - 环境变量 `v1:` 密文加解密密钥，未配置时关闭加密。

#### CORS

- **`CORS_ALLOWED_ORIGINS`**（默认 `*`）：
  在 `config/cors.yml` 中定义，但 `SecurityConfig` 当前未装配 CORS，同源部署下不依赖该配置。
- 同源部署基线：
  - 开发环境由 Vite 代理 `/api`，生产由网关或反向代理转发 `/api`。
  - 若需浏览器跨域直连后端，需先补齐后端 CORS 装配。

### 5.2 gRPC 引擎

#### 连接与开关

- **`GRPC_ENGINE_ENABLED`**（默认 `true`）：
  - 是否调用 C 引擎，关闭后变更分析直接使用本地启发式。
- **`GRPC_ENGINE_HOST` / `GRPC_ENGINE_PORT`**（默认 `localhost` / `9090`）：
  - 引擎地址。
- **`GRPC_USE_TLS`**（默认 `false`）：
  - 是否启用 TLS（注意变量名不是 `GRPC_ENGINE_USE_TLS`）。
- **`GRPC_TRUST_CERT_PATH`**（默认 空）：
  - CA 证书路径，`GRPC_USE_TLS=true` 时可选，为空时使用系统默认信任库。
- **`GRPC_ENGINE_DEADLINE_MILLIS`**（默认 `20000`）：
  - 单次调用超时（含首次建连），不要调回 3 秒。

#### 重试策略

- **`GRPC_ENGINE_RETRY_ENABLED`**（默认 `true`）：
  - gRPC 原生重试开关。
- **`GRPC_ENGINE_RETRY_MAX_ATTEMPTS`**（默认 `3`）：
  - 最大尝试次数（含首次），小于 2 视为关闭重试。
- **`GRPC_ENGINE_RETRY_INITIAL_BACKOFF_MILLIS`**（默认 `100`）：
  - 首次重试退避（毫秒）。
- **`GRPC_ENGINE_RETRY_MAX_BACKOFF_MILLIS`**（默认 `1000`）：
  - 最大重试退避（毫秒）。
- **`GRPC_ENGINE_RETRY_BACKOFF_MULTIPLIER`**（默认 `2.0`）：
  - 退避倍数。
- **`GRPC_ENGINE_RETRY_STATUS_CODES`**（默认 `UNAVAILABLE`）：
  - 可重试状态码，逗号分隔，默认不重试 `DEADLINE_EXCEEDED`。

#### 失败回落

- **`GRPC_ENGINE_FALLBACK_ENABLED`**（默认 `true`）：
  - 引擎失败时回落本地启发式
  - 关闭则异常交给全局异常处理器。

### 5.3 Python AI 服务

#### 服务连接

- **`AI_SERVICE_ENABLED`**（默认 `true`）：
  - 是否调用 AI，关闭时调用方收到明确的禁用异常。
- **`AI_SERVICE_URL`**（默认 `http://localhost:8000`）：
  - AI 服务基础地址。
- **`AI_SERVICE_TOKEN`**（默认 空）：
  - 服务间令牌，需与 AI 服务 `SERVICE_AUTH_TOKEN` 一致
  - 为空时不发送 `X-ATP-Token`
  - AI 非回环监听时必填。
- **`AI_SERVICE_CONNECT_TIMEOUT`**（默认 `5`）：
  - 建立连接超时（秒）。
- **`AI_SERVICE_READ_TIMEOUT`**（默认 `60`）：
  - 读取响应超时（秒）。

#### 重试策略

- **`AI_SERVICE_RETRY_ENABLED`**（默认 `true`）：
  - 失败重试开关，仅对服务不可用与调用超时生效。
- **`AI_SERVICE_RETRY_MAX_ATTEMPTS`**（默认 `2`）：
  - 最大尝试次数（含首次），小于 2 不重试。
- **`AI_SERVICE_RETRY_INITIAL_BACKOFF_MILLIS`**（默认 `200`）：
  - 首次重试退避（毫秒）。
- **`AI_SERVICE_RETRY_MAX_BACKOFF_MILLIS`**（默认 `1000`）：
  - 最大重试退避（毫秒）。
- **`AI_SERVICE_RETRY_BACKOFF_MULTIPLIER`**（默认 `2.0`）：
  - 退避倍数。

#### 知识检索

- **`AI_KNOWLEDGE_ENABLED`**（默认 `true`）：
  - 是否启用知识检索；关闭时检索端口直接返回空。
- **`AI_KNOWLEDGE_TOP_K`**（默认 `5`）：
  - 知识检索默认返回条数。
- **`AI_KNOWLEDGE_THRESHOLD`**（默认 `0.0`）：
  - 知识检索默认相似度阈值。
- **`AI_KNOWLEDGE_MAX_CANDIDATES`**（默认 `5000`）：
  - 单次检索下发的候选切片上限。
- **`AI_KNOWLEDGE_EMBEDDING_MODEL`**（默认 `qwen3-embedding:0.6b`）：
  - 期望向量模型，需与 AI 服务配置一致。

#### 记忆召回

- **`AI_MEMORY_ENABLED`**（默认 `true`）：
  - 是否启用记忆召回；关闭时不召回也不向量化。
- **`AI_MEMORY_TOP_K`**（默认 `3`）：
  - 记忆召回默认返回条数。
- **`AI_MEMORY_THRESHOLD`**（默认 `0.60`）：
  - 记忆召回默认相似度阈值。
- **`AI_MEMORY_MAX_CANDIDATES`**（默认 `500`）：
  - 单次召回下发的候选记忆上限。
- **`AI_MEMORY_EMBEDDING_MODEL`**（默认继承 `AI_KNOWLEDGE_EMBEDDING_MODEL`）：
  - 期望向量模型，默认 `qwen3-embedding:0.6b`。

### 5.4 执行管控与产物（环境变量映射）

#### 节点判活与补派发

- **`EXEC_NODE_OFFLINE_SECONDS`**（默认 `90`）：
  - 无心跳判定离线的秒数。
- **`EXEC_NODE_SCAN_INTERVAL_MS`**（默认 `30000`）：
  - 离线节点扫描间隔（毫秒）。
- **`EXEC_REDISPATCH_SCAN_INTERVAL_MS`**（默认 `30000`）：
  - pending 执行记录补派发巡检间隔（毫秒）。
- **`EXEC_REDISPATCH_PENDING_SECONDS`**（默认 `60`）：
  - pending 超过该秒数仍未派发才纳入补派发。
- **`EXEC_REDISPATCH_BATCH_SIZE`**（默认 `50`）：
  - 单轮补派发扫描任务数上限。

#### 执行日志

- **`EXEC_LOG_RETENTION_DAYS`**（默认 `7`）：
  - 执行过程日志 Redis 保留天数。
- **`EXEC_LOG_MAX_ENTRIES`**（默认 `5000`）：
  - 单个执行记录最大日志条数。

#### 产物与上传令牌

- **`EXEC_ARTIFACT_ROOT`**（默认 `./data/execution-artifacts`）：
  - 本地产物存储根目录。
- **`EXEC_ARTIFACT_PUBLIC_BASE_URL`**（默认 `/api/open-actions?action=executionArtifact.download&storageKey=`）：
  - 产物公共访问前缀。
- **`EXEC_NODE_TOKEN`**（必填，无默认值）：
  - 节点上传共享令牌；不得为空或 `atp-exec-node-dev`。
- **`EXEC_ARTIFACT_RETENTION_DAYS`**（默认 `30`）：
  - 产物保留天数，小于等于 0 关闭清理。
- **`EXEC_ARTIFACT_CLEANUP_CRON`**（默认 `0 30 3 * * ?`）：
  - 每日产物清理任务 cron。

#### 质量统计

**`QUALITY_DAILY_REFRESH_CRON`**（默认 `0 30 1 * * ?`）：每日质量统计重算 cron。

### 5.5 日志与暴露面

- **`LOG_LEVEL_ROOT`**（默认 `INFO`）：根日志级别。
- **`LOG_LEVEL_APP`**（默认 `DEBUG`）：`com.dwl` 业务日志级别。
- **`LOG_LEVEL_MYBATIS`**（默认 `DEBUG`）：`com.baomidou.mybatisplus` 日志级别。
- **`MYBATIS_LOG_IMPL`**（默认 `org.apache.ibatis.logging.stdout.StdOutImpl`）：MyBatis SQL 日志实现，生产设为 `org.apache.ibatis.logging.nologging.NoLoggingImpl`。
- **`SPRINGDOC_API_DOCS_ENABLED` / `SPRINGDOC_SWAGGER_UI_ENABLED`**（默认 `true` / `true`）：是否暴露接口文档与 Swagger UI，生产设为 `false`。
- **`MANAGEMENT_ENDPOINTS_INCLUDE`**（默认 `health,info,metrics,prometheus`）：Actuator 暴露端点，生产仅保留 `health`。
- **`MANAGEMENT_HEALTH_SHOW_DETAILS`**（默认 `always`）：健康明细可见范围，生产设为 `never`。

---

## 6. 执行管控与 MQ 配置

以下配置键已在 `config/execution.yml`、`config/mq.yml`、`config/git-polling.yml` 中声明环境变量占位符，未设置时取括号内默认值，也可直接修改配置文件；各键对应的环境变量名以配置文件中的占位符为准。

### 6.1 `atp.execution.*`

#### 配置键

- **`atp.execution.node-runtime-ttl-seconds`**（默认 `90`）：
  - 节点运行态缓存过期秒数。
- **`atp.execution.node-heartbeat-timeout-seconds`**（默认 `90`）：
  - 选点时认可的心跳有效期秒数。
- **`atp.execution.running-timeout-seconds`**（默认 `1800`）：
  - running 记录超时回收阈值（秒）。
- **`atp.execution.running-recovery-batch-size`**（默认 `100`）：
  - 单轮超时回收扫描记录上限。
- **`atp.execution.retry-backoff-base-ms`**（默认 `30000`）：
  - 结果重试退避基础毫秒数。
- **`atp.execution.retry-backoff-max-ms`**（默认 `600000`）：
  - 结果重试退避上限毫秒数。
- **`atp.execution.recovery.hard-timeout-seconds`**（默认 `7200`）：
  - 节点仍有在飞任务时的硬超时秒数。
- **`atp.execution.schedule-scan-interval-ms`**（默认 `30000`）：
  - 定时任务扫描间隔（毫秒）。
- **`atp.execution.running-recovery-interval-ms`**（默认 `60000`）：
  - 超时回收扫描间隔（毫秒）。

#### 启动校验规则

- `EXEC_NODE_TOKEN` 不得为空或使用公开默认值 `atp-exec-node-dev`。
- `running-timeout-seconds` 必须大于 0，且换算为毫秒后必须大于执行消息最长队列存活时间（`EXECUTION_COMMAND_TTL_MS=600000` 与 `EXECUTION_RESULT_TTL_MS=300000` 的较大值，即 600 秒）。
- `running-recovery-batch-size` 必须大于 0。
- `recovery.hard-timeout-seconds` 必须大于 `running-timeout-seconds`，默认 `7200 > 1800`。
- 任一规则不满足时启动失败（`IllegalStateException`）。

> 执行节点判活会同时读取 Redis 活跃标记与节点心跳。
> Redis 不可用时按「有活跃日志」处理，宁可暂不回收也不误回收长任务。
> 领域事件补发队列只在进程内，进程重启后未补发的事件会丢失。

### 6.2 `atp.mq.*`

#### 领域事件

- **`atp.mq.domain-event.max-pending`**（默认 `1000`）：
  - 本地补发队列最大事件数，超出后不再入队并记录错误。
- **`atp.mq.domain-event.retry-interval-ms`**（默认 `30000`）：
  - 领域事件本地补发间隔（毫秒）。
- **`atp.mq.domain-event.dead-letter.replay-enabled`**（默认 `true`）：
  - 死信自动重投开关。
- **`atp.mq.domain-event.dead-letter.max-replay`**（默认 `2`）：
  - 单条事件最大自动重投次数。
- **`atp.mq.domain-event.dead-letter.replay-interval-ms`**（默认 `30000`）：
  - 重投间隔基数（毫秒），按次数线性递增。

#### 执行结果

- **`atp.mq.execution-result.retry-enabled`**（默认 `true`）：
  - 执行结果受理失败重试开关。
- **`atp.mq.execution-result.max-retries`**（默认 `3`）：
  - 重试次数上限（不含首投）。
- **`atp.mq.execution-result.retry-delays-ms`**（默认 `10000,60000,300000`）：
  - 各次重试退避（毫秒），超出长度取最后一档。
- **`atp.mq.execution-result.persist-failure-record`**（默认 `true`）：
  - 是否写入受理失败记录。

### 6.3 定时任务

- **`atp.execution.schedule-scan-interval-ms`**（默认 `30000`）：
  - 定时任务扫描（fixedDelay）。
- **`atp.execution.redispatch-scan-interval-ms`**（默认 `30000`）：
  - pending 补派发巡检（fixedDelay）。
- **`atp.execution.node-scan-interval-ms`**（默认 `30000`）：
  - 离线节点扫描（fixedDelay）。
- **`atp.execution.running-recovery-interval-ms`**（默认 `60000`）：
  - running 记录超时回收扫描（fixedDelay）。
- **`atp.execution.artifact.cleanup-cron`**（默认 `0 30 3 * * ?`）：
  - 产物清理 cron。
- **`atp.mq.domain-event.retry-interval-ms`**（默认 `30000`）：
  - 领域事件本地补发（fixedDelay）。
- **`atp.git-polling.interval-ms`**（默认 `60000`）：
  - Git 仓库轮询（fixedDelay）。
- **`atp.quality.daily-refresh-cron`**（默认 `0 30 1 * * ?`）：
  - 每日质量统计重算 cron。

另有调试会话超时扫描，固定 `15000` 毫秒（`fixedDelay` 硬编码，不可配置）。

### 6.4 `atp.git-polling.*`

Git 仓库轮询兜底配置位于 `config/git-polling.yml`，`GitPollingScheduler` 仅在 `enabled=true` 时装配。

- **`atp.git-polling.enabled`**（默认 `false`，环境变量 `ATP_GIT_POLLING_ENABLED`）：
  - 是否启用 Git 仓库轮询兜底；本地演示或内网无法接收 Webhook 时开启。
- **`atp.git-polling.interval-ms`**（默认 `60000`，环境变量 `ATP_GIT_POLLING_INTERVAL_MS`）：
  - 轮询间隔（毫秒）。
- **`atp.git-polling.work-dir`**（默认 `./data/git-polling`，环境变量 `ATP_GIT_POLLING_WORK_DIR`）：
  - JGit 临时仓库工作目录，每个仓库在该目录下创建独立裸仓库做 fetch + log。
- **`atp.git-polling.max-commits-per-repo`**（默认 `50`，环境变量 `ATP_GIT_POLLING_MAX_COMMITS_PER_REPO`）：
  - 单轮扫描每个仓库最多处理的新提交数。
- **`atp.git-polling.fetch-timeout-seconds`**（默认 `30`，环境变量 `ATP_GIT_POLLING_FETCH_TIMEOUT_SECONDS`）：
  - fetch 超时时间（秒）。

---

## 7. 健康检查与访问入口

### 健康检查

```powershell
Invoke-WebRequest -UseBasicParsing 'http://localhost:8080/api/health'
```

```cmd
curl.exe -s http://localhost:8080/api/health
```

期望 HTTP 200，响应体：

```json
{"code":200,"message":"操作成功","data":{"status":"UP","service":"automated-test-platform-server","version":"1.0.0-SNAPSHOT"}}
```

### 访问入口

- Swagger UI 在 `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON 在 `http://localhost:8080/v3/api-docs`
- 健康检查在 `http://localhost:8080/actuator/health`

### 匿名白名单

以下路径无需 `Authorization` 头。

- **`/api/open-actions`**：
  - 开放动作入口（登录、刷新令牌、Webhook 回调、执行产物上传下载等）。
- **`/api/health`**：
  - 健康检查。
- **`/actuator/health`**：
  - Actuator 健康检查（仅 health，metrics 等端点仍需认证）。
- **`/v3/api-docs/**`**：
  - OpenAPI JSON。
- **`/swagger-ui.html`、`/swagger-ui/**`、`/doc.html`**：
  - Swagger UI。
- **`/error`**：
  - Spring Boot 错误页。

> 业务接口统一走 `POST /api/atp/actions`，请求体为 `{"action":"<资源>.<动作>","payload":{...}}`，必须携带 `Authorization: Bearer <token>`。
> `prod` profile 下 Swagger 与 OpenAPI 关闭，且启动校验强制该状态。
