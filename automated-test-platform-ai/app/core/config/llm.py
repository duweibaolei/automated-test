"""
LLM 配置分区
声明 LLM 开关、连接、采样与重试配置，并提供启用状态与配置完整性校验。

@Author ByDWL
"""

from pathlib import Path
from typing import Self

from pydantic import BaseModel, model_validator


class LlmSettings(BaseModel):
    """
    LLM 配置
    """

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
    LLM_MAX_TOKENS: int = 1024

    """
    LLM 是否开启思考模式；留空时由模型服务默认决定
    """
    LLM_ENABLE_THINKING: bool | None = None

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

    @model_validator(mode="after")
    def _validate_llm_config(self) -> Self:
        """
        校验 LLM 配置完整性
        启用 LLM 时，必须要么存在结构化配置文件，要么配齐旧版地址与模型，否则直接失败，
        避免静默回落到启发式。

        返回：
            Self: 配置实例

        异常：
            ValueError: 启用但缺少必填配置
        """
        if self.LLM_ENABLED and not self.has_structured_llm_config:
            if not self.LLM_BASE_URL.strip():
                raise ValueError("LLM_ENABLED=true 时必须配置 LLM_CONFIG_FILE 指向的结构化配置，或旧版 LLM_BASE_URL")
            if not self.LLM_MODEL.strip():
                raise ValueError("LLM_ENABLED=true 时必须配置 LLM_CONFIG_FILE 指向的结构化配置，或旧版 LLM_MODEL")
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
