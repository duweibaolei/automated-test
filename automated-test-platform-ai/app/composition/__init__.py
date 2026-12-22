"""
应用装配点
唯一知道具体实现的地方：构造 LLM 客户端、各能力的 LLM/规则分析器与服务，
并负责把配置、请求构造器、响应解析器、重试策略与回落执行器注入到使用方。
所有工厂均缓存，保持单例语义且无需可变模块级状态。

@Author ByDWL
"""

from functools import lru_cache

from app.composition.agents import (
    get_agent_context_store,
    get_agent_run_store,
    get_intent_resolver,
    get_master_agent,
)
from app.composition.capabilities import (
    get_case_generation_service,
    get_health_service,
    get_risk_service,
    get_root_cause_service,
    get_summary_service,
)
from app.composition.core import (
    get_dependency_state,
    get_llm_client,
    get_llm_config_provider,
    get_llm_fallback,
)
from app.composition.knowledge import (
    get_embedding_client,
    get_knowledge_prepare_service,
    get_knowledge_search_service,
    get_memory_embed_service,
    get_memory_search_service,
)
from app.dispatch import ActionDispatcher, ActionRegistry
from app.dispatch.modules.agent import (
    build_agent_get_run_action,
    build_agent_run_action,
    build_agent_submit_action,
    build_health_check_action,
)
from app.dispatch.modules.analysis import (
    build_case_generation_action,
    build_risk_assess_action,
    build_root_cause_action,
    build_summary_action,
)
from app.dispatch.modules.knowledge import (
    build_knowledge_prepare_action,
    build_knowledge_search_action,
    build_memory_embed_action,
    build_memory_search_action,
)

__all__ = [
    "get_action_dispatcher",
    "get_agent_context_store",
    "get_agent_run_store",
    "get_case_generation_service",
    "get_dependency_state",
    "get_embedding_client",
    "get_health_service",
    "get_intent_resolver",
    "get_knowledge_prepare_service",
    "get_knowledge_search_service",
    "get_llm_client",
    "get_llm_config_provider",
    "get_llm_fallback",
    "get_master_agent",
    "get_memory_embed_service",
    "get_memory_search_service",
    "get_risk_service",
    "get_root_cause_service",
    "get_summary_service",
]


@lru_cache(maxsize=1)
def get_action_dispatcher() -> ActionDispatcher:
    """
    获取统一动作调度器单例
    汇总全部业务动作描述符并注册到动作注册表，HTTP 接口只通过该调度器访问业务模块。

    返回：
        ActionDispatcher: 统一动作调度器
    """
    registry = ActionRegistry(
        [
            build_risk_assess_action(get_risk_service()),
            build_summary_action(get_summary_service()),
            build_root_cause_action(get_root_cause_service()),
            build_case_generation_action(get_case_generation_service()),
            build_knowledge_prepare_action(get_knowledge_prepare_service()),
            build_knowledge_search_action(get_knowledge_search_service()),
            build_memory_embed_action(get_memory_embed_service()),
            build_memory_search_action(get_memory_search_service()),
            build_agent_run_action(get_master_agent()),
            build_agent_submit_action(get_master_agent()),
            build_agent_get_run_action(get_master_agent()),
            build_health_check_action(get_health_service()),
        ]
    )
    return ActionDispatcher(registry)
