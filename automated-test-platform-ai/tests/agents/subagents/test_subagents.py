"""
子 Agent 测试
<p>
用能力桩验证入参映射、结果透传与类型窄化，不触碰真实 service 与 LLM。
</p>

@Author ByDWL
"""

import pytest

from app.agents.contracts.context import AgentExecutionContext
from app.agents.contracts.enums.agent_type import AgentType
from app.agents.contracts.enums.task_status import TaskStatus
from app.agents.contracts.output.plan import SubTask
from app.agents.contracts.tasks.case_generation import CaseGenerationTaskInput
from app.agents.contracts.tasks.risk import RiskTaskInput
from app.agents.contracts.tasks.root_cause import RootCauseTaskInput
from app.agents.contracts.tasks.summary import SummaryTaskInput
from app.agents.subagents.case_generation.agent import CaseGenerationAgent
from app.agents.subagents.risk.agent import RiskAgent
from app.agents.subagents.root_cause.agent import RootCauseAgent
from app.agents.subagents.summary.agent import SummaryAgent
from app.models.case_generation.result import CaseGenerationResult
from app.models.enums.analysis.risk_level import RiskLevel
from app.models.risk.result import RiskAssessmentResult
from app.models.root_cause.result import RootCauseResult
from app.models.summary.result import ChangeSummaryResult


class FakeRiskCapability:
    """
    风险评估能力桩
    """

    def __init__(self) -> None:
        self.calls: list[tuple[list[str], str]] = []
        self.result = RiskAssessmentResult(
            risk_level=RiskLevel.LOW,
            risk_factors=[],
            recommendation="r",
            affected_areas=[],
        )

    async def assess(self, changed_files: list[str], change_description: str = "") -> RiskAssessmentResult:
        self.calls.append((changed_files, change_description))
        return self.result


class FakeSummaryCapability:
    """
    变更摘要能力桩
    """

    def __init__(self) -> None:
        self.calls: list[tuple[list[str], str]] = []
        self.result = ChangeSummaryResult(summary="s", test_suggestions=[], changed_files=["a.java"])

    async def generate(self, changed_files: list[str], diff_content: str = "") -> ChangeSummaryResult:
        self.calls.append((changed_files, diff_content))
        return self.result


class FakeRootCauseCapability:
    """
    根因分析能力桩
    """

    def __init__(self) -> None:
        self.calls: list[tuple[str, str, str]] = []
        self.result = RootCauseResult(
            case_name="case",
            root_cause="cause",
            confidence=0.5,
            suggestions=[],
            error_message="error",
        )

    async def analyze(self, case_name: str, error_message: str, execution_log: str = "") -> RootCauseResult:
        self.calls.append((case_name, error_message, execution_log))
        return self.result


class FakeCaseCapability:
    """
    用例生成能力桩
    """

    def __init__(self) -> None:
        self.calls: list[tuple[str, str, str]] = []
        self.result = CaseGenerationResult(page_url="https://example.com", test_cases=[])

    async def generate(self, page_url: str, page_description: str, requirement: str = "") -> CaseGenerationResult:
        self.calls.append((page_url, page_description, requirement))
        return self.result


class TestSubAgents:
    """
    子 Agent 测试
    """

    async def test_risk_agent_maps_inputs_and_returns_result(self) -> None:
        """
        风险子 Agent 正确映射入参并透传结果
        """
        capability = FakeRiskCapability()
        task = SubTask(
            task_id="risk_analysis-0",
            agent_type=AgentType.RISK_ANALYSIS,
            inputs=RiskTaskInput(changed_files=["a.java"], change_description="改动"),
        )

        outcome = await RiskAgent(capability).execute(task, AgentExecutionContext())

        assert capability.calls == [(["a.java"], "改动")]
        assert outcome.status is TaskStatus.SUCCESS
        assert outcome.agent_type is AgentType.RISK_ANALYSIS
        assert outcome.result is capability.result
        assert outcome.latency_ms >= 0

    async def test_summary_agent_maps_inputs(self) -> None:
        """
        摘要子 Agent 正确映射入参
        """
        capability = FakeSummaryCapability()
        task = SubTask(
            task_id="summary-0",
            agent_type=AgentType.SUMMARY,
            inputs=SummaryTaskInput(changed_files=["a.java"], diff_content="diff"),
        )

        outcome = await SummaryAgent(capability).execute(task, AgentExecutionContext())

        assert capability.calls == [(["a.java"], "diff")]
        assert outcome.result is capability.result

    async def test_root_cause_agent_maps_inputs(self) -> None:
        """
        根因子 Agent 正确映射入参（日志可选）
        """
        capability = FakeRootCauseCapability()
        task = SubTask(
            task_id="root_cause-0",
            agent_type=AgentType.ROOT_CAUSE,
            inputs=RootCauseTaskInput(case_name="case", error_message="error"),
        )

        outcome = await RootCauseAgent(capability).execute(task, AgentExecutionContext())

        assert capability.calls == [("case", "error", "")]
        assert outcome.result is capability.result

    async def test_case_generation_agent_maps_inputs(self) -> None:
        """
        用例生成子 Agent 正确映射入参
        """
        capability = FakeCaseCapability()
        task = SubTask(
            task_id="case_generation-0",
            agent_type=AgentType.CASE_GENERATION,
            inputs=CaseGenerationTaskInput(page_url="https://example.com", page_description="登录页"),
        )

        outcome = await CaseGenerationAgent(capability).execute(task, AgentExecutionContext())

        assert capability.calls == [("https://example.com", "登录页", "")]
        assert outcome.result is capability.result

    async def test_wrong_input_type_raises_type_error(self) -> None:
        """
        入参类型不匹配时应抛 TypeError
        """
        task = SubTask(
            task_id="risk_analysis-0",
            agent_type=AgentType.RISK_ANALYSIS,
            inputs=SummaryTaskInput(changed_files=["a.java"]),
        )

        with pytest.raises(TypeError):
            await RiskAgent(FakeRiskCapability()).execute(task, AgentExecutionContext())

    def test_required_inputs_match_contract(self) -> None:
        """
        子 Agent 必填项来自统一常量
        """
        assert RiskAgent.required_inputs == frozenset({"changedFiles"})
        assert RootCauseAgent.required_inputs == frozenset({"caseName", "errorMessage"})
        assert CaseGenerationAgent.required_inputs == frozenset({"pageUrl", "pageDescription"})
        assert SummaryAgent.required_inputs == frozenset({"changedFiles"})
