"""
组合根核心工厂
构造依赖状态、结构化 LLM 配置提供者、LLM 客户端与回落执行器，全部保持单例语义。

@Author ByDWL
"""

from functools import lru_cache

from app.clients.llm import LLMClient, LLMRequestBuilder, LLMResponseParser, LLMRetryPolicy
from app.core.config import get_settings
from app.core.dependency_state import DependencyState
from app.core.llm_config import LlmConfigProvider
from app.services.llm_fallback import LLMFallbackExecutor


@lru_cache(maxsize=1)
def get_dependency_state() -> DependencyState:
    """
    获取依赖最近调用状态单例

    返回：
        DependencyState: 依赖状态记录
    """
    return DependencyState()


@lru_cache(maxsize=1)
def get_llm_config_provider() -> LlmConfigProvider:
    """
    获取结构化 LLM 配置提供者单例
    仅在 LLM 或 Embedding 启用时加载配置文件；两者都未启用时保持空实现，避免无谓读取本地文件。

    返回：
        LlmConfigProvider: 配置提供者
    """
    settings = get_settings()
    enabled = settings.LLM_ENABLED or settings.EMBEDDING_ENABLED
    return LlmConfigProvider(settings.LLM_CONFIG_FILE if enabled else None)


@lru_cache(maxsize=1)
def get_llm_client() -> LLMClient:
    """
    获取 LLM 客户端单例

    返回：
        LLMClient: LLM HTTP 客户端
    """
    settings = get_settings()
    return LLMClient(
        settings,
        LLMRequestBuilder(settings, get_llm_config_provider()),
        LLMResponseParser(),
        LLMRetryPolicy(settings.LLM_RETRY_TIMES),
        get_dependency_state(),
    )


@lru_cache(maxsize=1)
def get_llm_fallback() -> LLMFallbackExecutor:
    """
    获取 LLM 回落执行器单例

    返回：
        LLMFallbackExecutor: 回落执行器
    """
    return LLMFallbackExecutor(get_settings())
