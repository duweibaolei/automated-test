"""
应用装配点
唯一知道具体实现的地方：构造 LLM 客户端、各能力的 LLM/规则分析器与服务，
并负责把配置、请求构造器、响应解析器、重试策略与回落执行器注入到使用方。
所有工厂均缓存，保持单例语义且无需可变模块级状态。

@Author ByDWL
"""

from functools import lru_cache

from app.agents.contracts.enums.agent_type import AgentType
from app.agents.master.agent import MasterAgent
from app.agents.master.planning import LlmTaskPlanner
from app.agents.memory.in_memory_context_store import InMemoryContextStore
from app.agents.ports.intent_resolver import IntentResolverPort
from app.agents.ports.sub_agent import SubAgentPort
from app.agents.routing.composite_intent_resolver import CompositeIntentResolver
from app.agents.routing.llm_intent_resolver import LlmIntentResolver
from app.agents.routing.rule_intent_resolver import RuleIntentResolver
from app.agents.runstore.in_memory_run_store import InMemoryRunStore
from app.agents.subagents.case_generation.agent import CaseGenerationAgent
from app.agents.subagents.risk.agent import RiskAgent
from app.agents.subagents.root_cause.agent import RootCauseAgent
from app.agents.subagents.summary.agent import SummaryAgent
from app.clients.llm_client import LLMClient
from app.clients.llm_request import LLMRequestBuilder
from app.clients.llm_response import LLMResponseParser
from app.clients.llm_retry import LLMRetryPolicy
from app.core.config import get_settings
from app.core.dependency_state import DependencyState
from app.core.llm_config import LlmConfigProvider
from app.services.case_generation.llm_analyzer import CaseGenerationLLMAnalyzer
from app.services.case_generation.rule_analyzer import CaseGenerationRuleAnalyzer
from app.services.case_generation.service import CaseGenerationService
from app.services.health.service import HealthService
from app.services.knowledge.embedding_client import EmbeddingClient
from app.services.knowledge.prepare_service import KnowledgePrepareService
from app.services.knowledge.search_service import KnowledgeSearchService
from app.services.knowledge.vector_store import InMemoryVectorStore
from app.services.llm_fallback import LLMFallbackExecutor
from app.services.memory.embed_service import MemoryEmbedService
from app.services.risk.llm_analyzer import RiskLLMAnalyzer
from app.services.risk.rule_analyzer import RiskRuleAnalyzer
from app.services.risk.service import RiskService
from app.services.root_cause.llm_analyzer import RootCauseLLMAnalyzer
from app.services.root_cause.rule_analyzer import RootCauseRuleAnalyzer
from app.services.root_cause.service import RootCauseService
from app.services.summary.llm_analyzer import SummaryLLMAnalyzer
from app.services.summary.rule_analyzer import SummaryRuleAnalyzer
from app.services.summary.service import SummaryService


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


@lru_cache(maxsize=1)
def get_health_service() -> HealthService:
    """
    获取健康检查服务单例

    返回：
        HealthService: 健康检查服务
    """
    return HealthService(
        get_settings(),
        get_embedding_client(),
        get_dependency_state(),
    )


@lru_cache(maxsize=1)
def get_risk_service() -> RiskService:
    """
    获取风险评估服务单例

    返回：
        RiskService: 风险评估服务
    """
    return RiskService(
        RiskLLMAnalyzer(get_llm_client()),
        RiskRuleAnalyzer(),
        get_llm_fallback(),
    )


@lru_cache(maxsize=1)
def get_summary_service() -> SummaryService:
    """
    获取变更摘要服务单例

    返回：
        SummaryService: 变更摘要服务
    """
    return SummaryService(
        SummaryLLMAnalyzer(get_llm_client()),
        SummaryRuleAnalyzer(),
        get_llm_fallback(),
    )


@lru_cache(maxsize=1)
def get_root_cause_service() -> RootCauseService:
    """
    获取根因分析服务单例

    返回：
        RootCauseService: 根因分析服务
    """
    return RootCauseService(
        RootCauseLLMAnalyzer(get_llm_client()),
        RootCauseRuleAnalyzer(),
        get_llm_fallback(),
    )


@lru_cache(maxsize=1)
def get_case_generation_service() -> CaseGenerationService:
    """
    获取用例生成服务单例

    返回：
        CaseGenerationService: 用例生成服务
    """
    return CaseGenerationService(
        CaseGenerationLLMAnalyzer(get_llm_client()),
        CaseGenerationRuleAnalyzer(),
        get_llm_fallback(),
    )


@lru_cache(maxsize=1)
def get_embedding_client() -> EmbeddingClient:
    """
    获取 Embedding 客户端单例

    返回：
        EmbeddingClient: Embedding HTTP 客户端
    """
    return EmbeddingClient(get_settings(), get_llm_config_provider(), get_dependency_state())


@lru_cache(maxsize=1)
def get_knowledge_prepare_service() -> KnowledgePrepareService:
    """
    获取知识文档入库准备服务单例

    返回：
        KnowledgePrepareService: 入库准备服务
    """
    settings = get_settings()
    return KnowledgePrepareService(
        get_embedding_client(),
        max_chars=settings.KNOWLEDGE_CHUNK_MAX_CHARS,
        overlap=settings.KNOWLEDGE_CHUNK_OVERLAP,
        max_chunks=settings.KNOWLEDGE_MAX_CHUNKS,
    )


@lru_cache(maxsize=1)
def get_knowledge_search_service() -> KnowledgeSearchService:
    """
    获取知识检索服务单例

    返回：
        KnowledgeSearchService: 检索服务
    """
    return KnowledgeSearchService(
        get_embedding_client(),
        InMemoryVectorStore(),
        max_candidates=get_settings().SEARCH_MAX_CANDIDATES,
    )


@lru_cache(maxsize=1)
def get_memory_embed_service() -> MemoryEmbedService:
    """
    获取记忆向量化服务单例

    返回：
        MemoryEmbedService: 记忆向量化服务
    """
    return MemoryEmbedService(get_embedding_client())


@lru_cache(maxsize=1)
def get_agent_context_store() -> InMemoryContextStore:
    """
    获取短期上下文存储单例
    进程内实现，要求单 worker、单副本部署。

    返回：
        InMemoryContextStore: 上下文存储
    """
    settings = get_settings()
    return InMemoryContextStore(
        max_turns=settings.AGENT_CONTEXT_MAX_TURNS,
        ttl_seconds=settings.AGENT_CONTEXT_TTL_SECONDS,
    )


@lru_cache(maxsize=1)
def get_agent_run_store() -> InMemoryRunStore:
    """
    获取运行态存储单例
    进程内实现，重启即丢失，要求单 worker、单副本部署。

    返回：
        InMemoryRunStore: 运行态存储
    """
    return InMemoryRunStore(ttl_seconds=get_settings().AGENT_RUN_TTL_SECONDS)


@lru_cache(maxsize=1)
def get_intent_resolver() -> IntentResolverPort:
    """
    获取意图识别器单例
    规则识别为基线；配置开启 LLM 兜底时叠加组合识别（规则未命中由 LLM 判断）。

    返回：
        IntentResolverPort: 意图识别器
    """
    settings = get_settings()
    if settings.AGENT_LLM_INTENT_ENABLED:
        return CompositeIntentResolver(RuleIntentResolver(), LlmIntentResolver(get_llm_client()))
    return RuleIntentResolver()


@lru_cache(maxsize=1)
def get_master_agent() -> MasterAgent:
    """
    获取总 Agent 单例

    返回：
        MasterAgent: 总 Agent
    """
    settings = get_settings()
    agents: dict[AgentType, SubAgentPort] = {
        AgentType.RISK_ANALYSIS: RiskAgent(get_risk_service()),
        AgentType.SUMMARY: SummaryAgent(get_summary_service()),
        AgentType.ROOT_CAUSE: RootCauseAgent(get_root_cause_service()),
        AgentType.CASE_GENERATION: CaseGenerationAgent(get_case_generation_service()),
    }
    planner = LlmTaskPlanner(get_llm_client()) if settings.AGENT_LLM_PLANNER_ENABLED else None
    return MasterAgent(
        intent_resolver=get_intent_resolver(),
        agents=agents,
        context_store=get_agent_context_store(),
        run_store=get_agent_run_store(),
        task_planner=planner,
        model_version=settings.LLM_MODEL if settings.llm_enabled else None,
        task_timeout_seconds=settings.AGENT_TASK_TIMEOUT_SECONDS,
        total_timeout_seconds=settings.AGENT_TOTAL_TIMEOUT_SECONDS,
        retry_interval_seconds=settings.AGENT_RETRY_INTERVAL_SECONDS,
    )
