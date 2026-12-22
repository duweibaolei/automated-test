"""
Embedding 连接解析
优先级：EMBEDDING_* 显式配置 > 结构化 LLM 配置的当前 provider > 旧版 LLM_*；
每个字段独立回落，避免结构化配置下地址与密钥落成空串。

@Author ByDWL
"""

from app.core.config import Settings
from app.core.llm_config import LlmConfigProvider


def resolve_connection(
    settings: Settings,
    config_provider: LlmConfigProvider | None,
) -> tuple[str, str]:
    """
    解析实际地址与密钥

    参数：
        settings: 应用配置
        config_provider: 结构化 LLM 配置提供者

    返回：
        tuple[str, str]: 基础地址与密钥
    """
    base_url = settings.EMBEDDING_BASE_URL.strip()
    api_key = settings.EMBEDDING_API_KEY.strip()
    if base_url and api_key:
        return base_url, api_key

    connection = config_provider.resolve() if config_provider is not None else None
    if connection is not None:
        base_url = base_url or connection.base_url
        api_key = api_key or connection.api_key

    return base_url or settings.LLM_BASE_URL.strip(), api_key or settings.LLM_API_KEY.strip()


def readiness_reason(
    settings: Settings,
    config_provider: LlmConfigProvider | None,
) -> str | None:
    """
    检查向量化配置是否可用

    参数：
        settings: 应用配置
        config_provider: 结构化 LLM 配置提供者

    返回：
        str | None: 缺失原因；未启用或配置完整时返回 None
    """
    if not settings.EMBEDDING_ENABLED:
        return None
    base_url, _ = resolve_connection(settings, config_provider)
    if not base_url:
        return "Embedding 已启用但缺少 EMBEDDING_BASE_URL、LLM_BASE_URL 或结构化 LLM 配置"
    if not settings.EMBEDDING_MODEL.strip():
        return "Embedding 已启用但缺少 EMBEDDING_MODEL"
    if settings.EMBEDDING_DIM <= 0:
        return "Embedding 已启用但缺少 EMBEDDING_DIM"
    return None
