"""
LLM 请求构造器
只负责把提示词与配置转换为 HTTP 请求描述（URL、Header、Body），
不发送请求、不处理重试、不解析响应。

@Author ByDWL
"""

from dataclasses import dataclass
from typing import Any

from app.core.config import Settings
from app.core.llm_config import LlmConfigProvider, LlmConnection


@dataclass(frozen=True)
class LLMRequest:
    """
    LLM HTTP 请求描述
    """

    """
    完整请求地址
    """
    url: str

    """
    请求头
    """
    headers: dict[str, str]

    """
    请求体
    """
    body: dict[str, Any]


class LLMRequestBuilder:
    """
    LLM 请求构造器
    """

    def __init__(self, settings: Settings, config_provider: LlmConfigProvider | None = None) -> None:
        """
        初始化构造器

        参数：
            settings: 应用配置
            config_provider: 结构化配置提供者；未提供或未加载到配置时使用旧版单密钥配置
        """
        self._settings = settings
        self._config_provider = config_provider

    def build(self, prompt: str, system_prompt: str | None = None) -> LLMRequest:
        """
        构造一次对话补全请求
        结构化配置优先：存在时模型、地址与密钥均取自配置文件；否则回落到旧版环境变量。

        参数：
            prompt: 用户提示词
            system_prompt: 系统提示词(可选)

        返回：
            LLMRequest: 请求描述
        """
        connection = self._config_provider.resolve() if self._config_provider is not None else None
        model_name = connection.model_name if connection is not None else self._settings.LLM_MODEL
        base_url = connection.base_url if connection is not None else self._settings.LLM_BASE_URL
        api_key = self._resolve_api_key(connection)

        messages: list[dict[str, str]] = []
        if system_prompt:
            messages.append({"role": "system", "content": system_prompt})
        messages.append({"role": "user", "content": prompt})

        body: dict[str, Any] = {
            "model": model_name,
            "messages": messages,
            "temperature": self._settings.LLM_TEMPERATURE,
            "max_tokens": self._settings.LLM_MAX_TOKENS,
        }
        if self._settings.LLM_ENABLE_THINKING is not None:
            body["enable_thinking"] = self._settings.LLM_ENABLE_THINKING

        headers = {"Content-Type": "application/json"}
        if api_key:
            headers["Authorization"] = f"Bearer {api_key}"

        url = f"{base_url.rstrip('/')}/chat/completions"

        return LLMRequest(url=url, headers=headers, body=body)

    def _resolve_api_key(self, connection: LlmConnection | None) -> str:
        """
        解析本次请求使用的密钥

        参数：
            connection: 结构化配置解析出的连接，未启用时为 None

        返回：
            str: 密钥明文，可能为空
        """
        if connection is not None:
            return connection.api_key
        return self._settings.LLM_API_KEY.strip()
