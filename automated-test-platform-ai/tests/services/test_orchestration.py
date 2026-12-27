"""
服务编排测试
<p>
通过注入假分析器验证：LLM 成功时走 LLM，LLM 返回 None 时回落到规则。
</p>

@Author ByDWL
"""

import pytest

from app.clients.exceptions import LLMCallError
from app.core.config import get_settings
from app.models.case_generation.result import CaseGenerationResult
from app.models.enums.analysis.result_source import ResultSource
from app.models.enums.analysis.risk_level import RiskLevel
from app.models.enums.llm.llm_status import LLMStatus
from app.models.knowledge.context import KnowledgeContextItem
from app.models.memory.context import MemoryContextItem
from app.models.risk.result import RiskAssessmentResult
from app.models.root_cause.result import RootCauseResult
from app.models.summary.result import ChangeSummaryResult
from app.services.case_generation.service import CaseGenerationService
from app.services.llm_fallback import LLMFallbackExecutor
from app.services.risk.service import RiskService
from app.services.root_cause.service import RootCauseService
from app.services.summary.service import SummaryService


def _fallback() -> LLMFallbackExecutor:
    """
    按当前配置构造回落执行器

    返回：
        LLMFallbackExecutor: 回落执行器
    """
    return LLMFallbackExecutor(get_settings())


@pytest.fixture(autouse=True)
def _enable_llm(monkeypatch: pytest.MonkeyPatch) -> None:
    """
    默认启用 LLM，便于验证严格/非严格分支

    参数：
        monkeypatch: pytest 环境变量补丁工具
    """
    monkeypatch.setenv("LLM_ENABLED", "true")
    monkeypatch.setenv("LLM_BASE_URL", "https://llm.test/v1")
    monkeypatch.setenv("LLM_MODEL", "test-model")
    monkeypatch.setenv("LLM_API_KEY", "test-key")
    monkeypatch.setenv("LLM_MOCK", "false")
    monkeypatch.setenv("LLM_STRICT_ENABLED", "false")
    get_settings.cache_clear()


class FakeRiskLLM:
    """
    假 LLM 风险评估器
    """

    def __init__(
        self,
        result: RiskAssessmentResult | None,
        error: LLMCallError | None = None,
    ) -> None:
        self._result = result
        self._error = error
        self.called = False

    async def analyze(
        self,
        changed_files: list[str],
        change_description: str,
        knowledge_context: list[KnowledgeContextItem] | None = None,
        memory_context: list[MemoryContextItem] | None = None,
    ) -> RiskAssessmentResult | None:
        self.called = True
        self.knowledge_context = knowledge_context
        self.memory_context = memory_context
        if self._error is not None:
            raise self._error
        return self._result


class FakeRiskRule:
    """
    假规则风险评估器
    """

    def __init__(self, result: RiskAssessmentResult) -> None:
        self._result = result
        self.called = False

    def analyze(self, changed_files: list[str], change_description: str) -> RiskAssessmentResult:
        self.called = True
        return self._result


class FakeSummaryLLM:
    """
    假 LLM 摘要分析器
    """

    def __init__(self, result: ChangeSummaryResult | None) -> None:
        self._result = result
        self.knowledge_context: list[KnowledgeContextItem] | None = None

    async def generate(
        self,
        changed_files: list[str],
        diff_content: str,
        knowledge_context: list[KnowledgeContextItem] | None = None,
        memory_context: list[MemoryContextItem] | None = None,
    ) -> ChangeSummaryResult | None:
        self.knowledge_context = knowledge_context
        self.memory_context = memory_context
        return self._result


class FakeSummaryRule:
    """
    假规则摘要分析器
    """

    def __init__(self, result: ChangeSummaryResult) -> None:
        self._result = result
        self.called = False

    def generate(self, changed_files: list[str]) -> ChangeSummaryResult:
        self.called = True
        return self._result


class FakeRootCauseLLM:
    """
    假 LLM 根因分析器
    """

    def __init__(self, result: RootCauseResult | None) -> None:
        self._result = result

    async def analyze(self, case_name: str, error_message: str, execution_log: str) -> RootCauseResult | None:
        return self._result


class FakeRootCauseRule:
    """
    假规则根因分析器
    """

    def __init__(self, result: RootCauseResult) -> None:
        self._result = result
        self.called = False

    def analyze(self, case_name: str, error_message: str, execution_log: str) -> RootCauseResult:
        self.called = True
        return self._result


class FakeCaseLLM:
    """
    假 LLM 用例生成器
    """

    def __init__(self, result: CaseGenerationResult | None) -> None:
        self._result = result
        self.knowledge_context: list[KnowledgeContextItem] | None = None

    async def generate(
        self,
        page_url: str,
        page_description: str,
        requirement: str,
        knowledge_context: list[KnowledgeContextItem] | None = None,
        memory_context: list[MemoryContextItem] | None = None,
    ) -> CaseGenerationResult | None:
        self.knowledge_context = knowledge_context
        return self._result


class FakeCaseRule:
    """
    假规则用例生成器
    """

    def __init__(self, result: CaseGenerationResult) -> None:
        self._result = result
        self.called = False

    def generate(self, page_url: str, page_description: str, requirement: str) -> CaseGenerationResult:
        self.called = True
        return self._result


def _risk_result(source: ResultSource) -> RiskAssessmentResult:
    return RiskAssessmentResult(
        risk_level=RiskLevel.LOW,
        risk_factors=[],
        recommendation="test",
        affected_areas=[],
        source=source,
    )


def _summary_result(source: ResultSource) -> ChangeSummaryResult:
    return ChangeSummaryResult(
        summary="test",
        test_suggestions=[],
        changed_files=["a.java"],
        source=source,
    )


def _root_cause_result(source: ResultSource) -> RootCauseResult:
    return RootCauseResult(
        case_name="case",
        root_cause="cause",
        confidence=0.5,
        suggestions=[],
        error_message="error",
        source=source,
    )


def _case_result(source: ResultSource) -> CaseGenerationResult:
    return CaseGenerationResult(page_url="https://example.com", test_cases=[], source=source)


class TestServiceOrchestration:
    """
    服务编排测试
    """

    async def test_risk_prefers_llm(self) -> None:
        """
        LLM 有结果时不调用规则
        """
        llm_result = _risk_result(ResultSource.LLM)
        rule = FakeRiskRule(_risk_result(ResultSource.HEURISTIC))

        result = await RiskService(FakeRiskLLM(llm_result), rule, _fallback()).assess(["a.java"])

        assert result is llm_result
        assert rule.called is False

    async def test_risk_falls_back_to_rules(self) -> None:
        """
        LLM 无结果时回落规则
        """
        rule = FakeRiskRule(_risk_result(ResultSource.HEURISTIC))

        result = await RiskService(FakeRiskLLM(None), rule, _fallback()).assess(["a.java"])

        assert result.source == ResultSource.HEURISTIC
        assert result.llm_status == LLMStatus.INVALID_OUTPUT
        assert rule.called is True

    async def test_risk_disabled_bypasses_llm(self, monkeypatch: pytest.MonkeyPatch) -> None:
        """
        未启用时直接走规则
        """
        monkeypatch.setenv("LLM_MOCK", "true")
        get_settings.cache_clear()
        llm = FakeRiskLLM(_risk_result(ResultSource.LLM))
        rule = FakeRiskRule(_risk_result(ResultSource.HEURISTIC))

        result = await RiskService(llm, rule, _fallback()).assess(["a.java"])

        assert result.source == ResultSource.HEURISTIC
        assert result.llm_status == LLMStatus.DISABLED
        assert llm.called is False
        assert rule.called is True

    async def test_risk_falls_back_on_call_error(self) -> None:
        """
        调用失败且非严格模式时回落规则
        """
        error = LLMCallError(LLMStatus.TIMEOUT, "timeout")
        rule = FakeRiskRule(_risk_result(ResultSource.HEURISTIC))

        result = await RiskService(FakeRiskLLM(None, error), rule, _fallback()).assess(["a.java"])

        assert result.source == ResultSource.HEURISTIC
        assert result.llm_status == LLMStatus.TIMEOUT
        assert rule.called is True

    async def test_risk_raises_on_call_error_in_strict_mode(self, monkeypatch: pytest.MonkeyPatch) -> None:
        """
        严格模式下调用失败应抛错
        """
        monkeypatch.setenv("LLM_STRICT_ENABLED", "true")
        get_settings.cache_clear()
        error = LLMCallError(LLMStatus.HTTP_ERROR, "boom", http_status=500)
        rule = FakeRiskRule(_risk_result(ResultSource.HEURISTIC))

        with pytest.raises(LLMCallError):
            await RiskService(FakeRiskLLM(None, error), rule, _fallback()).assess(["a.java"])

        assert rule.called is False

    async def test_summary_prefers_llm(self) -> None:
        """
        摘要优先使用 LLM
        """
        llm_result = _summary_result(ResultSource.LLM)
        rule = FakeSummaryRule(_summary_result(ResultSource.HEURISTIC))

        result = await SummaryService(FakeSummaryLLM(llm_result), rule, _fallback()).generate(["a.java"])

        assert result is llm_result
        assert rule.called is False

    async def test_summary_falls_back_to_rules(self) -> None:
        """
        摘要 LLM 失败时回落规则
        """
        rule = FakeSummaryRule(_summary_result(ResultSource.HEURISTIC))

        result = await SummaryService(FakeSummaryLLM(None), rule, _fallback()).generate(["a.java"])

        assert result.source == ResultSource.HEURISTIC
        assert rule.called is True

    async def test_root_cause_prefers_llm(self) -> None:
        """
        根因优先使用 LLM
        """
        llm_result = _root_cause_result(ResultSource.LLM)
        rule = FakeRootCauseRule(_root_cause_result(ResultSource.HEURISTIC))

        result = await RootCauseService(FakeRootCauseLLM(llm_result), rule, _fallback()).analyze("case", "error")

        assert result is llm_result
        assert rule.called is False

    async def test_root_cause_falls_back_to_rules(self) -> None:
        """
        根因 LLM 失败时回落规则
        """
        rule = FakeRootCauseRule(_root_cause_result(ResultSource.HEURISTIC))

        result = await RootCauseService(FakeRootCauseLLM(None), rule, _fallback()).analyze("case", "error")

        assert result.source == ResultSource.HEURISTIC
        assert rule.called is True

    async def test_case_generation_prefers_llm(self) -> None:
        """
        用例生成优先使用 LLM
        """
        llm_result = _case_result(ResultSource.LLM)
        rule = FakeCaseRule(_case_result(ResultSource.HEURISTIC))

        result = await CaseGenerationService(FakeCaseLLM(llm_result), rule, _fallback()).generate("url", "desc")

        assert result is llm_result
        assert rule.called is False

    async def test_case_generation_falls_back_to_rules(self) -> None:
        """
        用例生成 LLM 失败时回落规则
        """
        rule = FakeCaseRule(_case_result(ResultSource.HEURISTIC))

        result = await CaseGenerationService(FakeCaseLLM(None), rule, _fallback()).generate("url", "desc")

        assert result.source == ResultSource.HEURISTIC
        assert rule.called is True

    async def test_summary_forwards_knowledge_context(self) -> None:
        """
        知识上下文只透传给 LLM 路径
        """
        llm = FakeSummaryLLM(_summary_result(ResultSource.LLM))
        rule = FakeSummaryRule(_summary_result(ResultSource.HEURISTIC))
        context = [_context_item()]

        await SummaryService(llm, rule, _fallback()).generate(["a.java"], "", context)

        assert llm.knowledge_context == context
        assert rule.called is False

    async def test_risk_forwards_knowledge_context(self) -> None:
        """
        风险评估把知识上下文透传给 LLM 路径
        """
        llm = FakeRiskLLM(_risk_result(ResultSource.LLM))
        rule = FakeRiskRule(_risk_result(ResultSource.HEURISTIC))
        context = [_context_item()]

        await RiskService(llm, rule, _fallback()).assess(["a.java"], "", context)

        assert llm.knowledge_context == context
        assert rule.called is False

    async def test_case_generation_forwards_knowledge_context(self) -> None:
        """
        用例生成把知识上下文透传给 LLM 路径
        """
        llm = FakeCaseLLM(_case_result(ResultSource.LLM))
        rule = FakeCaseRule(_case_result(ResultSource.HEURISTIC))
        context = [_context_item()]

        await CaseGenerationService(llm, rule, _fallback()).generate("url", "desc", "", context)

        assert llm.knowledge_context == context
        assert rule.called is False


def _context_item() -> KnowledgeContextItem:
    """
    构造知识上下文片段

    返回：
        KnowledgeContextItem: 知识上下文片段
    """
    return KnowledgeContextItem(
        chunk_id=1,
        document_id=2,
        document_title="登录模块说明",
        content="登录失败时先校验账号状态",
        score=0.9,
    )
