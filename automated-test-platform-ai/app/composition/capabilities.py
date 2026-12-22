"""
组合根分析能力工厂
构造四个分析能力服务与健康检查服务，全部保持单例语义。

@Author ByDWL
"""

from functools import lru_cache

from app.composition.core import get_dependency_state, get_llm_client, get_llm_fallback
from app.composition.knowledge import get_embedding_client
from app.core.config import get_settings
from app.services.case_generation.llm_analyzer import CaseGenerationLLMAnalyzer
from app.services.case_generation.rule_analyzer import CaseGenerationRuleAnalyzer
from app.services.case_generation.service import CaseGenerationService
from app.services.health.service import HealthService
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
