"""
服务运行与 Agent 编排配置
声明服务监听、Java 回调与 Agent 编排相关配置项，供 Settings 聚合读取。

@Author ByDWL
"""

from typing import Self

from pydantic import BaseModel, model_validator

from app.core.constants.agent import (
    DEFAULT_AGENT_RETRY_INTERVAL_SECONDS,
    DEFAULT_AGENT_TASK_TIMEOUT_SECONDS,
    DEFAULT_AGENT_TOTAL_TIMEOUT_SECONDS,
)

"""
回环监听地址，未配置共享令牌时只允许这些取值
"""
LOOPBACK_HOSTS = frozenset({"127.0.0.1", "localhost", "::1"})

"""
共享令牌最小长度
"""
MIN_SERVICE_AUTH_TOKEN_LENGTH = 16


class RuntimeSettings(BaseModel):
    """
    服务运行与 Agent 编排配置
    """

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

    @model_validator(mode="after")
    def _validate_service_auth(self) -> Self:
        """
        校验入站鉴权与监听地址
        非回环监听必须配置共享令牌，避免无鉴权服务直接暴露；配置令牌时要求足够长度。

        返回：
            Self: 配置实例

        异常：
            ValueError: 监听地址与令牌组合不安全
        """
        host = self.SERVICE_HOST.strip().lower()
        token = self.SERVICE_AUTH_TOKEN.strip()
        if host not in LOOPBACK_HOSTS and not token:
            raise ValueError("SERVICE_HOST 非回环地址时必须配置 SERVICE_AUTH_TOKEN，或改为监听 127.0.0.1 由网关转发")
        if token and len(token) < MIN_SERVICE_AUTH_TOKEN_LENGTH:
            raise ValueError(f"SERVICE_AUTH_TOKEN 长度不足 {MIN_SERVICE_AUTH_TOKEN_LENGTH}，请使用足够随机的共享令牌")
        return self
