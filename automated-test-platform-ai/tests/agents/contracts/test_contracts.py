"""
Agent 契约测试
<p>
验证 camelCase 输入输出、联合入参判别与能力结果序列化。
</p>

@Author ByDWL
"""

from app.agents.contracts.enums.agent_type import AgentType
from app.agents.contracts.enums.task_status import TaskStatus
from app.agents.contracts.input.request import AgentRunRequest
from app.agents.contracts.output.outcome import SubTaskOutcome
from app.agents.contracts.output.plan import SubTask
from app.agents.contracts.tasks.risk import RiskTaskInput
from app.models.enums.analysis.risk_level import RiskLevel
from app.models.risk.result import RiskAssessmentResult


def _risk_result() -> RiskAssessmentResult:
    """
    构造风险结果

    返回：
        RiskAssessmentResult: 风险结果
    """
    return RiskAssessmentResult(
        risk_level=RiskLevel.HIGH,
        risk_factors=[],
        recommendation="执行登录回归",
        affected_areas=["登录"],
    )


class TestAgentRunRequest:
    """
    编排请求契约测试
    """

    def test_accepts_camel_case(self) -> None:
        """
        应接受 Java 侧 camelCase 入参
        """
        request = AgentRunRequest.model_validate(
            {
                "runId": "run_abc",
                "sessionId": "session-1",
                "changedFiles": ["a.java"],
                "changeDescription": "改动",
                "intents": ["risk_analysis"],
            }
        )

        assert request.run_id == "run_abc"
        assert request.session_id == "session-1"
        assert request.changed_files == ["a.java"]
        assert request.intents == [AgentType.RISK_ANALYSIS]

    def test_serializes_camel_case(self) -> None:
        """
        输出应统一为 camelCase
        """
        request = AgentRunRequest(run_id="run_abc", session_id="session-1")

        data = request.model_dump(by_alias=True)

        assert data["runId"] == "run_abc"
        assert "run_id" not in data


class TestSubTaskContracts:
    """
    子任务契约测试
    """

    def test_inputs_union_is_typed(self) -> None:
        """
        inputs 应为强类型联合而非裸 dict
        """
        task = SubTask(
            task_id="risk_analysis-0",
            agent_type=AgentType.RISK_ANALYSIS,
            inputs=RiskTaskInput(changed_files=["a.java"]),
        )

        assert isinstance(task.inputs, RiskTaskInput)
        assert task.inputs.agent_type == "risk_analysis"

    def test_outcome_serializes_capability_result(self) -> None:
        """
        结果应按能力模型以 camelCase JSON 输出
        """
        outcome = SubTaskOutcome(
            task_id="risk_analysis-0",
            agent_type=AgentType.RISK_ANALYSIS,
            status=TaskStatus.SUCCESS,
            result=_risk_result(),
        )

        data = outcome.model_dump(by_alias=True, mode="json")

        assert isinstance(data["result"], dict)
        assert data["result"]["riskLevel"] == "high"
        assert data["result"]["source"] == "heuristic"
        assert data["agentType"] == "risk_analysis"
