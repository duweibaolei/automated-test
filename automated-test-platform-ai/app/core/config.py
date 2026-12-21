"""
AI 服务配置管理
基于 pydantic-settings 的类型安全配置管理，支持环境变量和 .env 文件。

@Author ByDWL
"""

from functools import lru_cache
from pathlib import Path

from pydantic import model_validator
from pydantic_settings import BaseSettings, SettingsConfigDict

from app.core.constants.agent import (
    DEFAULT_AGENT_RETRY_INTERVAL_SECONDS,
    DEFAULT_AGENT_TASK_TIMEOUT_SECONDS,
    DEFAULT_AGENT_TOTAL_TIMEOUT_SECONDS,
)
from app.core.constants.knowledge import (
    DEFAULT_KNOWLEDGE_CHUNK_MAX_CHARS,
    DEFAULT_KNOWLEDGE_CHUNK_OVERLAP,
    DEFAULT_KNOWLEDGE_MAX_CHUNKS,
)
from app.core.constants.request_limits import MAX_REQUEST_BYTES as DEFAULT_MAX_REQUEST_BYTES

"""
回环监听地址，未配置共享令牌时只允许这些取值
"""
LOOPBACK_HOSTS = frozenset({"127.0.0.1", "localhost", "::1"})

"""
共享令牌最小长度
"""
MIN_SERVICE_AUTH_TOKEN_LENGTH = 16


class Settings(BaseSettings):
    """
    应用配置
    从环境变量和 .env 文件读取配置，所有字段均有默认值。
    """

    model_config = SettingsConfigDict(
        env_file=".env",
        env_file_encoding="utf-8",
        case_sensitive=False,
    )

    # ==================== 服务配置 ====================

    """
    服务监听地址；默认只监听回环，非回环监听必须配置共享令牌
    """
    SERVICE_HOST: str = "127.0.0.1"

    """
    服务监听端口
    """
    SERVICE_PORT: int = 8000

    """
    入站共享令牌；非空时全部接口要求 X-ATP-Token 请求头
    """
    SERVICE_AUTH_TOKEN: str = ""

    """
    Java 侧 AI 客户端读超时(秒)，仅用于校验本服务超时预算，不参与请求
    """
    JAVA_READ_TIMEOUT_SECONDS: int = 60

    """
    日志级别
    """
    LOG_LEVEL: str = "DEBUG"

    """
    日志格式：json=结构化JSON，console=彩色可读格式
    """
    LOG_FORMAT: str = "console"

    # ==================== Java 后端回调 ====================

    """
    Java 后端服务地址
    """
    JAVA_SERVICE_URL: str = "http://localhost:8080"

    # ==================== Agent 编排 ====================

    """
    单任务超时(秒)，需低于 Java 侧 read-timeout
    """
    AGENT_TASK_TIMEOUT_SECONDS: int = DEFAULT_AGENT_TASK_TIMEOUT_SECONDS

    """
    单次编排总预算(秒)
    """
    AGENT_TOTAL_TIMEOUT_SECONDS: int = DEFAULT_AGENT_TOTAL_TIMEOUT_SECONDS

    """
    可重试错误的重试间隔(秒)
    """
    AGENT_RETRY_INTERVAL_SECONDS: float = DEFAULT_AGENT_RETRY_INTERVAL_SECONDS

    """
    短期上下文保留轮次
    """
    AGENT_CONTEXT_MAX_TURNS: int = 20

    """
    短期上下文 TTL(秒)
    """
    AGENT_CONTEXT_TTL_SECONDS: int = 1800

    """
    异步运行结果 TTL(秒)
    """
    AGENT_RUN_TTL_SECONDS: int = 3600

    """
    意图识别规则未命中时是否启用 LLM 兜底
    """
    AGENT_LLM_INTENT_ENABLED: bool = False

    """
    多意图编排是否启用 LLM 计划分支（校验失败自动降级规则计划）
    """
    AGENT_LLM_PLANNER_ENABLED: bool = False

    # ==================== LLM 配置 ====================

    """
    是否启用 LLM（与 API Key 解耦）
    """
    LLM_ENABLED: bool = False

    """
    结构化配置路径；文件存在时优先于旧版单密钥环境变量
    """
    LLM_CONFIG_FILE: str = "config/llm.local.json"

    """
    LLM API 密钥（旧版单密钥方式），内网无鉴权时留空
    """
    LLM_API_KEY: str = ""

    """
    LLM 完整基础地址（含协议、网关前缀与版本段）
    """
    LLM_BASE_URL: str = ""

    """
    LLM 模型名称
    """
    LLM_MODEL: str = ""

    """
    LLM 请求超时(秒)；必须小于任务与总预算，且叠加重试后不超过总预算
    """
    LLM_TIMEOUT: int = 20

    """
    LLM 最大输出 token 数
    """
    LLM_MAX_TOKENS: int = 2048

    """
    LLM 采样温度
    """
    LLM_TEMPERATURE: float = 0.2

    """
    LLM 失败重试次数（429/5xx/超时）
    """
    LLM_RETRY_TIMES: int = 1

    """
    LLM 严格模式：调用失败直接报错，不回落规则
    """
    LLM_STRICT_ENABLED: bool = False

    """
    LLM 是否校验 TLS 证书
    """
    LLM_VERIFY_SSL: bool = True

    """
    强制使用启发式结果，不调用 LLM
    """
    LLM_MOCK: bool = False

    # ==================== Embedding 配置 ====================

    """
    是否启用向量化；关闭时知识库入库直接报错
    """
    EMBEDDING_ENABLED: bool = False

    """
    Embedding 完整基础地址，为空时回落结构化 LLM 配置的地址，再回落 LLM_BASE_URL
    """
    EMBEDDING_BASE_URL: str = ""

    """
    Embedding 密钥，为空时回落结构化 LLM 配置的密钥，再回落 LLM_API_KEY；内网无鉴权时留空
    """
    EMBEDDING_API_KEY: str = ""

    """
    向量模型名称，必须显式配置
    """
    EMBEDDING_MODEL: str = ""

    """
    向量维度，必须与模型一致且显式配置
    """
    EMBEDDING_DIM: int = 0

    """
    单次 Embedding 请求的文本条数
    """
    EMBEDDING_BATCH_SIZE: int = 16

    """
    Embedding 请求超时(秒)
    """
    EMBEDDING_TIMEOUT: int = 30

    """
    Embedding 失败重试次数（429/5xx/网络异常）
    """
    EMBEDDING_RETRY_TIMES: int = 1

    """
    单次检索允许的候选切片上限
    """
    SEARCH_MAX_CANDIDATES: int = 5000

    """
    单切片最大字符数
    """
    KNOWLEDGE_CHUNK_MAX_CHARS: int = DEFAULT_KNOWLEDGE_CHUNK_MAX_CHARS

    """
    相邻切片重叠字符数
    """
    KNOWLEDGE_CHUNK_OVERLAP: int = DEFAULT_KNOWLEDGE_CHUNK_OVERLAP

    """
    单文档切片数量上限
    """
    KNOWLEDGE_MAX_CHUNKS: int = DEFAULT_KNOWLEDGE_MAX_CHUNKS

    """
    HTTP 请求体最大字节数，超过直接拒绝
    """
    MAX_REQUEST_BYTES: int = DEFAULT_MAX_REQUEST_BYTES

    @model_validator(mode="after")
    def _validate_timeout_budget(self) -> "Settings":
        """
        校验 LLM 超时与任务、总预算、Java 读超时的关系
        串行调用下必须满足单次 LLM 超时 < 任务预算 < 总预算 < Java 读超时，
        且叠加全部重试后不超过总预算，否则 AI 仍在重试时 Java 已读超时断开。

        返回：
            Settings: 配置实例

        异常：
            ValueError: 超时层级或重试预算不成立
        """
        llm_timeout = self.LLM_TIMEOUT
        task_budget = self.AGENT_TASK_TIMEOUT_SECONDS
        total_budget = self.AGENT_TOTAL_TIMEOUT_SECONDS
        read_timeout = self.JAVA_READ_TIMEOUT_SECONDS
        if not llm_timeout < task_budget < total_budget < read_timeout:
            raise ValueError(
                "超时层级必须满足 LLM_TIMEOUT < AGENT_TASK_TIMEOUT_SECONDS "
                "< AGENT_TOTAL_TIMEOUT_SECONDS < JAVA_READ_TIMEOUT_SECONDS"
            )
        attempts = self.LLM_RETRY_TIMES + 1
        if llm_timeout * attempts >= total_budget:
            raise ValueError(
                f"LLM_TIMEOUT({llm_timeout}) × 尝试次数({attempts}) 必须小于 "
                f"AGENT_TOTAL_TIMEOUT_SECONDS({total_budget})，否则重试会超出总预算"
            )
        return self

    @model_validator(mode="after")
    def _validate_service_auth(self) -> "Settings":
        """
        校验入站鉴权与监听地址
        非回环监听必须配置共享令牌，避免无鉴权服务直接暴露；配置令牌时要求足够长度。

        返回：
            Settings: 配置实例

        异常：
            ValueError: 监听地址与令牌组合不安全
        """
        host = self.SERVICE_HOST.strip().lower()
        token = self.SERVICE_AUTH_TOKEN.strip()
        if host not in LOOPBACK_HOSTS and not token:
            raise ValueError(
                "SERVICE_HOST 非回环地址时必须配置 SERVICE_AUTH_TOKEN，"
                "或改为监听 127.0.0.1 由网关转发"
            )
        if token and len(token) < MIN_SERVICE_AUTH_TOKEN_LENGTH:
            raise ValueError(
                f"SERVICE_AUTH_TOKEN 长度不足 {MIN_SERVICE_AUTH_TOKEN_LENGTH}，请使用足够随机的共享令牌"
            )
        return self

    @model_validator(mode="after")
    def _validate_llm_config(self) -> "Settings":
        """
        校验 LLM 配置完整性
        启用 LLM 时，必须要么存在结构化配置文件，要么配齐旧版地址与模型，否则直接失败，
        避免静默回落到启发式。

        返回：
            Settings: 配置实例

        异常：
            ValueError: 启用但缺少必填配置
        """
        if self.LLM_ENABLED and not self.has_structured_llm_config:
            if not self.LLM_BASE_URL.strip():
                raise ValueError(
                    "LLM_ENABLED=true 时必须配置 LLM_CONFIG_FILE 指向的结构化配置，或旧版 LLM_BASE_URL"
                )
            if not self.LLM_MODEL.strip():
                raise ValueError(
                    "LLM_ENABLED=true 时必须配置 LLM_CONFIG_FILE 指向的结构化配置，或旧版 LLM_MODEL"
                )
        return self

    @property
    def has_structured_llm_config(self) -> bool:
        """
        是否存在结构化 LLM 配置

        返回：
            bool: 配置文件是否存在
        """
        path = self.LLM_CONFIG_FILE.strip()
        return bool(path) and Path(path).is_file()

    @property
    def llm_enabled(self) -> bool:
        """
        LLM 是否可用
        显式开关打开、结构化配置存在或旧版地址与模型均已配置、且未强制 mock 时返回 True。

        返回：
            bool: 是否启用真实 LLM
        """
        if not self.LLM_ENABLED or self.LLM_MOCK:
            return False
        if self.has_structured_llm_config:
            return True
        return bool(self.LLM_BASE_URL.strip()) and bool(self.LLM_MODEL.strip())


@lru_cache
def get_settings() -> Settings:
    """
    获取应用配置单例

    返回：
        Settings: 应用配置实例
    """
    return Settings()
