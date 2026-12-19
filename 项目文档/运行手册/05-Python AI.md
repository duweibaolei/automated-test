# Python AI 服务

> `automated-test-platform-ai` 的环境、启动、健康检查、LLM 配置、降级行为与接口清单。

---

## 1. 环境与依赖

### 运行时与依赖

**工作目录**：`automated-test-platform-ai`（仓库根目录下）。

- Python 版本要求 `>=3.12`（`pyproject.toml` 的 `requires-python`），`.python-version` 为 `3.12`。
- 本机基础解释器 `G:\software\Development\Python\python-3.12.9\python.exe` 为 Python 3.12.9，现有 `.venv` 实测为 Python 3.12.13。
- 依赖管理使用 `uv`，`uv.lock` 已存在。
- `dev` 额外依赖包含 `ruff`、`pytest`、`pytest-asyncio`、`respx`、`mypy`。本机已有 `.venv`，实测 `.venv\Scripts\python.exe` 可导入 `fastapi`（0.162.5）、`uvicorn`（0.54.0）、`httpx`（0.28.1）。

### 首次安装

先按 [01-本机工具链](01-本机工具链.md) 初始化 `$Uv`。

```powershell
cd automated-test-platform-ai
& $Uv sync --extra dev
```

```cmd
set "AtpDevRoot=G:\software\Development"
set "Uv=%AtpDevRoot%\Python\uv\uv.exe"
cd /d automated-test-platform-ai
"%Uv%" sync --extra dev
```

### 配置准备

- 复制 `.env.example` 为 `.env` 后按需修改。
- PowerShell：`Copy-Item .env.example .env`。
- cmd：`copy /Y .env.example .env`。
- `.env` 与 `config/llm.local.json` 均已被 `.gitignore` 忽略。
- `.env`、`LLM_CONFIG_FILE` 等相对路径均按进程工作目录解析，启动前需进入 `automated-test-platform-ai` 目录。

---

## 2. 启动

### 启动命令

```powershell
cd automated-test-platform-ai
.\.venv\Scripts\python.exe -m uvicorn app.main:app --host 127.0.0.1 --port 8000
```

```cmd
cd /d automated-test-platform-ai
.venv\Scripts\python.exe -m uvicorn app.main:app --host 127.0.0.1 --port 8000
```

### 启动日志

启动成功日志关键行（`app/lifecycle.py`）：

```text
AI 服务启动中 | host=127.0.0.1 port=8000 log_level=DEBUG log_format=console llm_enabled=True
INFO:     Uvicorn running on http://127.0.0.1:8000 (Press CTRL+C to quit)
```

### 注意事项

- **监听地址**
  - 实际监听地址与端口由 uvicorn 的 `--host` / `--port` 决定
  - `.env` 中的 `SERVICE_HOST` / `SERVICE_PORT`（默认 `127.0.0.1` / `8000`）用于启动日志与鉴权校验，两者应保持一致。
  - 非回环 `SERVICE_HOST`（不是 `127.0.0.1`、`localhost`、`::1`）必须配置 `SERVICE_AUTH_TOKEN`，且令牌长度至少 16 位，否则 `Settings` 校验直接失败。
- **超时预算**
  - 启动时校验 `LLM_TIMEOUT < AGENT_TASK_TIMEOUT_SECONDS < AGENT_TOTAL_TIMEOUT_SECONDS < JAVA_READ_TIMEOUT_SECONDS`，且 `LLM_TIMEOUT × (LLM_RETRY_TIMES + 1) < AGENT_TOTAL_TIMEOUT_SECONDS`
  - 不满足时启动失败（`ValueError`）。
  - 默认值满足 `20 < 50 < 55 < 60`，且 `20 × 2 = 40 < 55`。`JAVA_READ_TIMEOUT_SECONDS` 只是服务侧自校验上限，实际读超时由 Java `ai-client` 的 `AI_SERVICE_READ_TIMEOUT` 决定，调整任一侧都要同步另一侧。
- **LLM 配置校验**
  - `LLM_ENABLED=true` 时，若既没有 `LLM_CONFIG_FILE` 指向的配置文件，也未配齐旧版 `LLM_BASE_URL` 与 `LLM_MODEL`，启动阶段校验失败（`ValueError`）。
- **关闭行为**
  - 关闭时（Ctrl+C）会释放进程内复用的 Embedding HTTP 客户端。

---

## 3. 监听地址与共享令牌

### 变量定义

- **`SERVICE_HOST`**（默认 `127.0.0.1`）：
  - 监听地址
  - 非回环地址必须同时配置 `SERVICE_AUTH_TOKEN`，否则启动失败。
- **`SERVICE_PORT`**（默认 `8000`）：
  - 端口配置，用于启动日志
  - 实际绑定以 uvicorn `--port` 为准。
- **`SERVICE_AUTH_TOKEN`**（默认 空）：
  - 共享令牌，长度至少 16 个字符；配置后全部 `/api/**` 请求必须携带 `X-ATP-Token` 请求头。

### 鉴权规则

- 未配置令牌时只允许回环监听，供同机 Java 调用，不对外暴露。
- 配置令牌后，缺失或不匹配统一返回 HTTP 401 的 `R` 响应。
- `/api/health` 同样在鉴权范围内，`/docs` 与 `/openapi.json` 不受令牌约束。
- 令牌需要与 Java `ai-client` 的 `AI_SERVICE_TOKEN` 保持一致，Java 侧配置见 [04-JAVA 后端](04-JAVA%20后端.md) 第 5.3 节。

---

## 4. 健康检查

### 检查命令

```powershell
Invoke-WebRequest -UseBasicParsing 'http://127.0.0.1:8000/api/health'
```

```cmd
curl.exe -s http://127.0.0.1:8000/api/health
```

配置 `SERVICE_AUTH_TOKEN` 后需追加请求头，否则返回 401。

```powershell
Invoke-WebRequest -UseBasicParsing 'http://127.0.0.1:8000/api/health' `
  -Headers @{ 'X-ATP-Token' = $env:SERVICE_AUTH_TOKEN }
```

需先设置 `SERVICE_AUTH_TOKEN` 环境变量：

```cmd
set "SERVICE_AUTH_TOKEN=<共享令牌>"
curl.exe -s -H "X-ATP-Token: %SERVICE_AUTH_TOKEN%" http://127.0.0.1:8000/api/health
```

### 期望响应

`llmMode=llm`、无降级时：

```json
{"code":200,"message":"操作成功","data":{"status":"UP","version":"0.1.0","llmMode":"llm","reasons":[]},"timestamp":1794760125631}
```

### 字段说明

- `message` 固定为 `操作成功`，与 Java 侧 `R<T>` 对齐。
- `timestamp` 为毫秒时间戳。
- `llmMode` 取 `llm` 表示真实 LLM 已启用（`LLM_ENABLED=true`、`LLM_MOCK=false` 且配置可用）
  - 取 `mock` 表示未启用 LLM 或 `LLM_MOCK=true`，业务接口走规则/启发式。
  - **不存在 `heuristic` 取值**。
- `status` 取 `UP` 表示无降级原因
  - 取 `DEGRADED` 表示 Embedding 已启用但缺少地址/模型/维度、最近一次 Embedding 调用失败，或最近一次 LLM 调用抛出 `LLMCallError`（非严格模式），`reasons` 给出具体原因
  - 取 `DOWN` 表示 `LLM_STRICT_ENABLED=true` 且 LLM 已启用时，最近一次 LLM 调用抛出 `LLMCallError`。

- 健康检查不主动探测外部依赖，只检查 Embedding 配置完整性并读取进程内最近一次调用状态（`DependencyState`），进程重启后状态清空。
- Java 侧只读取 `status`、`version` 与 `llmMode`，新增 `reasons` 不影响反序列化。

### 接口文档

- 接口文档在 `http://127.0.0.1:8000/docs`
- OpenAPI JSON：`http://127.0.0.1:8000/openapi.json`。
- 配置 `SERVICE_AUTH_TOKEN` 后文档页可打开，但调用 `/api/**` 接口仍需在请求头携带 `X-ATP-Token`。

---

## 5. `config/llm.local.json` 结构

### 文件结构

`config/llm.example.json` 是占位模板，真实密钥只放在 `config/llm.local.json`（已被 `.gitignore` 忽略）。结构为「provider → 模型 → 密钥列表」三层，另含 `version`、`selection` 与 `active`：

```json
{
  "version": 1,
  "selection": "default",
  "active": { "provider": "modelscope", "model": "Qwen/Qwen3.8-27B" },
  "providers": [
    {
      "name": "modelscope",
      "base_url": "https://api-inference.modelscope.cn/v1",
      "models": [
        {
          "name": "Qwen/Qwen3.8-27B",
          "keys": [
            { "id": "local-default", "key": "<真实密钥>", "owner": "负责人", "remark": "备注" }
          ],
          "default_key": "local-default"
        }
      ]
    }
  ]
}
```

### 校验约束

- `version` 仅支持 `1`
  - 所有层级拒绝未知字段（`extra="forbid"`）。
  - `active.provider` 必须存在于 `providers[].name`，`active.model` 必须存在于该 provider 的 `models[].name`
  - provider 名称全局唯一，模型名称在 provider 内唯一。
- `base_url` 是 OpenAI 兼容基础地址（含协议、网关前缀与版本段，如 `.../v1`）
  - 服务只在其后拼接 `/chat/completions`，不会自动补 `/v1`
  - 以 `/chat/completions` 结尾会被校验拒绝。
- 每个模型的 `keys` 至少一把
  - `id` 在模型内唯一
  - `default_key` 若填写必须存在于 `keys`
  - `caller_keys` 的值必须指向存在的密钥 `id`。密钥条目字段为 `id`（必填）、`key`（必填）、`owner`（可选，默认空串）、`remark`（可选，默认空串）。
- 配置文件仅在 `LLM_ENABLED=true` 或 `EMBEDDING_ENABLED=true` 时加载，两者均为 `false` 时不读取该文件。
- 真实密钥不得写入 `.env`、代码、日志或受版本控制文件。

### 密钥选择策略

- `selection` 可选 `default` / `round_robin` / `caller`，全局默认 `default`，模型级 `selection` 覆盖全局策略。
- `default` 取 `default_key`，未设置时取 `keys` 第一把。
- `round_robin` 在进程内按 `provider/模型` 轮询。
- `caller` 按 `caller_keys[caller_id]` 选择，未命中回落默认密钥——当前 HTTP 契约未传 `caller_id`，实际按默认密钥处理。

### `.env` 中的 LLM 配置

```dotenv
LLM_ENABLED=true
LLM_CONFIG_FILE=config/llm.local.json
LLM_MOCK=false
```

- **`LLM_ENABLED`**（默认 `false`）：
  - 是否启用 LLM（与 API Key 解耦）。
- **`LLM_CONFIG_FILE`**（默认 `config/llm.local.json`）：
  - 结构化配置路径
  - 文件存在时优先于旧版单密钥配置。
- **`LLM_BASE_URL`**（默认 空）：
  - 旧版单密钥方式的完整基础地址（含协议、网关前缀与版本段），服务只拼接 `/chat/completions`。
- **`LLM_MODEL`**（默认 空）：
  - 旧版单密钥方式的模型名称。
- **`LLM_API_KEY`**（默认 空）：
  - 旧版单密钥方式的密钥；为空时不发送 `Authorization` 头。
- **`LLM_TIMEOUT`**（默认 `20`）：
  - 单次请求超时（秒），需满足超时预算。
- **`LLM_MAX_TOKENS`**（默认 `2048`）：
  - 最大输出 token 数。
- **`LLM_TEMPERATURE`**（默认 `0.2`）：
  - 采样温度。
- **`LLM_RETRY_TIMES`**（默认 `1`）：
  - 429/500/502/503/504 与超时重试次数。
- **`LLM_STRICT_ENABLED`**（默认 `false`）：
  - 严格模式，LLM 调用失败返回 5003/5004，不回落规则。
- **`LLM_VERIFY_SSL`**（默认 `true`）：
  - 是否校验 TLS 证书。
- **`LLM_MOCK`**（默认 `false`）：
  - 强制使用启发式结果，不调用 LLM。

---

## 6. 配置缺失/异常时的降级行为

### 开关与配置来源

- **`LLM_ENABLED=false`**：不调用 LLM，业务接口走规则/启发式；`llmMode=mock`，结果 `source=heuristic`、`llmStatus=disabled`。
- **`LLM_MOCK=true`**：
  - 强制不调用 LLM，行为同上，`llmMode=mock`；`LLM_ENABLED=true` 时仍会执行配置完整性校验。
- **`LLM_ENABLED=true`、`LLM_MOCK=false` 且 `LLM_CONFIG_FILE` 指向文件存在**：
  - 使用结构化配置调用真实模型，`llmMode=llm`。
- **`LLM_ENABLED=true` 且结构化文件不存在，但旧版 `LLM_BASE_URL` 与 `LLM_MODEL` 配齐**：
  - 回落到旧版单密钥配置，`LLM_API_KEY` 可空。
- **`LLM_ENABLED=true` 且既无结构化文件、也未配齐旧版 `LLM_BASE_URL` / `LLM_MODEL`**：
  - 启动阶段配置校验失败（`ValueError`），避免静默降级。

### 配置文件异常

- **`LLM_CONFIG_FILE` 文件存在，但 JSON 非法或字段校验失败**：
  - 首次构造配置提供者时抛 `RuntimeError`（不跳过）
  - 该请求由全局异常处理器返回 HTTP 500 `服务内部错误`，需保证文件合法。

### 调用失败与严格模式

- **LLM 调用抛 `LLMCallError`（超时、HTTP 错误、业务错误、响应结构非法）且 `LLM_STRICT_ENABLED=false`**：
  - 回落规则结果，`source=heuristic`，`llmStatus` 为失败类型（`timeout` / `http_error` / `business_error` / `invalid_response`），响应仍为 HTTP 200 + 业务结果。
- **LLM 返回内容不是合法 JSON、结果校验失败或为空（分析器返回 `None`）**：
  - 无论是否严格模式，均回落规则结果，`source=heuristic`、`llmStatus=invalid_output`。
- **`LLM_STRICT_ENABLED=true` 且 LLM 调用抛 `LLMCallError`**：
  - 不回落，返回 HTTP 200，响应体业务码 `5003`（超时）或 `5004`（其他失败）。
  - 此时健康检查 `status=DOWN`，非严格模式则为 `DEGRADED`。

### 重试与结果标记

- LLM 请求重试仅对超时与 HTTP `429/500/502/503/504` 生效，最多重试 `LLM_RETRY_TIMES` 次（默认 1 次，总尝试次数为 `LLM_RETRY_TIMES + 1`），退避为 `0.5 × (attempt + 1)` 秒。
- 其他错误立即失败。
- 每个能力结果都携带 `source`（`llm` / `heuristic`）与 `llmStatus`（`ok` / `disabled` / `timeout` / `http_error` / `business_error` / `invalid_response` / `invalid_output`），供 Java 侧区分真实模型结果与启发式兜底。
- `LLM_STRICT_ENABLED=true` 只对 `LLMCallError` 生效。
- LLM 返回不可用输出（`None`）时仍会回落规则，不会被严格模式拦截。

---

## 7. 接口清单

接口以 `app/api` 路由为准，统一返回 `R<T>`。

- **`GET /api/health`**：健康检查。
- **`POST /api/risk-assessment`**：风险评估。
- **`POST /api/summary`**：变更摘要。
- **`POST /api/root-cause`**：根因分析。
- **`POST /api/case-generation`**：用例生成。
- **`POST /api/agent/run`**：同步编排；相同 `runId` 已存在时返回原结果。
- **`POST /api/agent/runs`**：异步编排，立即返回 `runId`；相同 `runId` 不重复编排。
- **`GET /api/agent/runs/{run_id}`**：按 `runId` 查询编排结果；不存在返回 `code=404`。
- **`POST /api/knowledge/prepare`**：知识文档切分与向量化；写库由 Java 承担。
- **`POST /api/knowledge/search`**：知识语义检索；对候选切片做余弦打分，返回切片 ID 与分数。
- **`POST /api/memory/embed`**：记忆文本批量向量化；落库与去重由 Java 承担。
- **`POST /api/memory/search`**：记忆语义召回；返回记忆 ID 与分数。

### 字段与编排约定

- 请求与响应字段同时接受 snake_case 与 camelCase 输入，输出统一使用 camelCase。
- Agent 编排失败终态通过 `status=failed` 与 `errors` 表达，不向 HTTP 层抛异常。
- 运行记录按 `AGENT_RUN_TTL_SECONDS` 保留，可通过 `GET /api/agent/runs/{run_id}` 轮询到终态。

---

## 8. 关键环境变量

### 服务与日志

`SERVICE_HOST`、`SERVICE_PORT`、`SERVICE_AUTH_TOKEN` 的定义与约束见第 3 节。

- **`JAVA_READ_TIMEOUT_SECONDS`**（默认 `60`）：
  - Java 侧 AI 客户端读超时（秒），仅用于超时预算校验。
- **`JAVA_SERVICE_URL`**（默认 `http://localhost:8080`）：
  - Java 后端地址。
  - Agent 内建工具读取变更分析补丁时请求 `/api/analysis/changes/{id}/diff`（单次超时 8 秒）。
  - 当前 Java 侧未检索到该路径映射，联调前需核对两端路径一致。
- **`LOG_LEVEL`**（默认 `DEBUG`）：
  - 日志级别。
- **`LOG_FORMAT`**（默认 `console`）：
  - `console` 为可读格式，`json` 为结构化日志。

### Agent 编排

- **`AGENT_TASK_TIMEOUT_SECONDS`**（默认 `50`）：单任务超时（秒）。
- **`AGENT_TOTAL_TIMEOUT_SECONDS`**（默认 `55`）：单次编排总预算（秒）。
- **`AGENT_RETRY_INTERVAL_SECONDS`**（默认 `0.2`）：可重试错误的重试间隔（秒）。
- **`AGENT_CONTEXT_MAX_TURNS`**（默认 `20`）：短期上下文保留轮次。
- **`AGENT_CONTEXT_TTL_SECONDS`**（默认 `1800`）：短期上下文 TTL（秒）。
- **`AGENT_RUN_TTL_SECONDS`**（默认 `3600`）：异步运行结果 TTL（秒）。
- **`AGENT_LLM_INTENT_ENABLED`**（默认 `false`）：规则意图未命中时是否启用 LLM 兜底。
- **`AGENT_LLM_PLANNER_ENABLED`**（默认 `false`）：多意图编排是否启用 LLM 计划分支（校验失败自动降级规则计划）。

### Embedding 与知识库

- **`EMBEDDING_ENABLED`**（默认 `false`）：是否启用向量化；知识库入库依赖该开关。
- **`EMBEDDING_BASE_URL`**（默认 空）：
  - 为空时回落结构化 LLM 配置地址，再回落 `LLM_BASE_URL`。
  - 服务只在其后拼接 `/embeddings`。
- **`EMBEDDING_API_KEY`**（默认 空）：为空时回落结构化 LLM 配置密钥，再回落 `LLM_API_KEY`。
- **`EMBEDDING_MODEL`**（默认 空）：向量模型名称，必须显式配置。
- **`EMBEDDING_DIM`**（默认 `0`）：向量维度，必须与模型一致且显式配置（大于 0）。
- **`EMBEDDING_BATCH_SIZE`**（默认 `16`）：单次请求的文本条数。
- **`EMBEDDING_TIMEOUT`**（默认 `30`）：请求超时（秒）。
- **`EMBEDDING_RETRY_TIMES`**（默认 `1`）：失败重试次数（429/5xx 与网络异常）。
- **`SEARCH_MAX_CANDIDATES`**（默认 `5000`）：单次检索候选切片上限。
- **`KNOWLEDGE_CHUNK_MAX_CHARS`**（默认 `800`）：单切片最大字符数。
- **`KNOWLEDGE_CHUNK_OVERLAP`**（默认 `100`）：相邻切片重叠字符数。
- **`KNOWLEDGE_MAX_CHUNKS`**（默认 `2000`）：单文档切片数量上限，超出返回 400 与知识库业务码。
- **`MAX_REQUEST_BYTES`**（默认 `8388608`）：HTTP 请求体最大字节数，超出返回 413。

---

## 9. 错误码与请求限制

### 请求体限制

- `MAX_REQUEST_BYTES` 默认 `8388608`（8 MiB），中间件按 `Content-Length` 判断，超出返回 HTTP 413。
- 未提供 `Content-Length` 的分块请求放行，由部署层网关限制。
- `KNOWLEDGE_MAX_CHUNKS` 默认 `2000`，单文档切片数超过上限返回 HTTP 400 与知识库业务码。

### 错误响应

- 成功时 HTTP 200、`code=200`
- 入站令牌缺失或无效时 HTTP 401、`code=401`
- 请求体超过上限时 HTTP 413、`code=413`
- 请求参数校验失败时 HTTP 422、`code=422`
- 服务内部错误时 HTTP 500、`code=500`
- 知识库请求参数非法（候选超限、维度不一致、切片超限等）时 HTTP 400、`code=7102`
- 知识库向量化失败或 Embedding 未启用时 HTTP 200、`code=7101`
- LLM 调用超时（严格模式）时 HTTP 200、`code=5003`
- LLM 调用失败（严格模式）时 HTTP 200、`code=5004`

### 补充说明

- 错误码枚举还定义了 `5101`（风险评估参数错误）
- `5102`（变更摘要生成失败）
- `5103`（根因分析失败）
- `5104`（用例生成失败），当前代码中未产生。

业务接口统一返回 `R<T>`：`{"code":200,"message":"操作成功","data":...,"timestamp":<毫秒>}`

LLM 严格模式的 `5003/5004` 也以 HTTP 200 + 业务码返回，调用方需判断响应体 `code`。