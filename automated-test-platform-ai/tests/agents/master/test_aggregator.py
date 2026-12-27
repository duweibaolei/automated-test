"""
汇总器测试

@Author ByDWL
"""

from app.agents.contracts.enums.agent_type import AgentType
from app.agents.contracts.enums.run_status import RunStatus
from app.agents.contracts.enums.task_status import TaskStatus
from app.agents.contracts.output.outcome import SubTaskError, SubTaskOutcome
from app.agents.master.aggregator import (
    build_memory_candidates,
    build_result,
    build_summary,
    collect_errors,
    determine_status,
)
from app.models.enums.analysis.risk_level import RiskLevel
from app.models.risk.result import RiskAssessmentResult
from app.models.root_cause.result import RootCauseResult


def _risk_success() -> SubTaskOutcome:
    return SubTaskOutcome(
        task_id="risk_analysis-0",
        agent_type=AgentType.RISK_ANALYSIS,
        status=TaskStatus.SUCCESS,
        result=RiskAssessmentResult(
            risk_level=RiskLevel.HIGH,
            risk_factors=[],
            recommendation="执行登录回归",
            affected_areas=["登录"],
        ),
    )


def _root_cause_success() -> SubTaskOutcome:
    return SubTaskOutcome(
        task_id="root_cause-0",
        agent_type=AgentType.ROOT_CAUSE,
        status=TaskStatus.SUCCESS,
        result=RootCauseResult(
            case_name="case",
            root_cause="选择器失效",
            confidence=0.8,
            suggestions=[],
            error_message="Timeout waiting for selector",
        ),
    )


def _failed() -> SubTaskOutcome:
    return SubTaskOutcome(
        task_id="summary-0",
        agent_type=AgentType.SUMMARY,
        status=TaskStatus.FAILED,
        error=SubTaskError(code="subtask_failed", message="boom", retryable=False),
    )


def _skipped() -> SubTaskOutcome:
    return SubTaskOutcome(
        task_id="summary-0",
        agent_type=AgentType.SUMMARY,
        status=TaskStatus.SKIPPED,
        error=SubTaskError(code="missing_inputs", message="缺少必填参数：changedFiles", retryable=False),
    )


class TestAggregator:
    """
    汇总器测试
    """

    def test_determine_status(self) -> None:
        """
        状态判定：全成功/部分/全失败/空
        """
        assert determine_status([_risk_success(), _root_cause_success()]) is RunStatus.SUCCESS
        assert determine_status([_risk_success(), _failed()]) is RunStatus.PARTIAL
        assert determine_status([_failed(), _skipped()]) is RunStatus.FAILED
        assert determine_status([]) is RunStatus.FAILED

    def test_build_summary_uses_agent_labels(self) -> None:
        """
        成功摘要使用中文能力名
        """
        summary = build_summary([_risk_success(), _root_cause_success()], RunStatus.SUCCESS)

        assert "风险分析" in summary
        assert "根因分析" in summary

    def test_collect_errors_includes_skipped(self) -> None:
        """
        错误汇总包含跳过原因
        """
        errors = collect_errors([_failed(), _skipped()])

        assert [error.code for error in errors] == ["subtask_failed", "missing_inputs"]

    def test_memory_candidates_from_risk_and_root_cause(self) -> None:
        """
        风险与根因产出记忆候选，并去重
        """
        candidates = build_memory_candidates(
            [_risk_success(), _root_cause_success(), _risk_success()],
            changed_files=["src/main/java/com/dwl/service/login/LoginService.java"],
        )

        assert [candidate.source_type for candidate in candidates] == ["risk_analysis", "root_cause"]
        assert candidates[0].pattern_key == "high|service/login"
        assert candidates[1].pattern_value == "选择器失效"

    def test_risk_pattern_key_distinguishes_modules(self) -> None:
        """
        同一风险等级在不同模块下生成不同记忆键
        """
        first = build_memory_candidates(
            [_risk_success()], changed_files=["src/service/login/LoginService.java"]
        )
        second = build_memory_candidates(
            [_risk_success()], changed_files=["src/service/order/OrderService.java"]
        )

        assert first[0].pattern_key == "high|service/login"
        assert second[0].pattern_key == "high|service/order"

    def test_risk_pattern_key_falls_back_to_file_type(self) -> None:
        """
        没有目录时记忆键退回文件类型
        """
        candidates = build_memory_candidates([_risk_success()], changed_files=["LoginService.java"])

        assert candidates[0].pattern_key == "high|type:java"

    def test_risk_pattern_key_marks_unknown_without_files(self) -> None:
        """
        没有变更文件时记忆键标记 unknown
        """
        candidates = build_memory_candidates([_risk_success()])

        assert candidates[0].pattern_key == "high|unknown"

    def test_build_result_fills_fields(self) -> None:
        """
        运行结果字段完整
        """
        result = build_result(
            run_id="run_x",
            session_id="s1",
            intents=[AgentType.RISK_ANALYSIS],
            outcomes=[_risk_success(), _failed()],
            elapsed_ms=12,
            model_version=None,
            changed_files=["src/service/login/LoginService.java"],
        )

        assert result.status is RunStatus.PARTIAL
        assert result.elapsed_ms == 12
        assert result.intents == [AgentType.RISK_ANALYSIS]
        assert len(result.errors) == 1
        assert result.memory_candidates
        assert result.memory_candidates[0].pattern_key == "high|service/login"
