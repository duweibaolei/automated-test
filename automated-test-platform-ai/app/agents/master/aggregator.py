"""
结果汇总器
纯函数：状态判定、确定性摘要、错误汇总与记忆候选；不调用 LLM、不拼业务提示词。

@Author ByDWL
"""

from collections.abc import Sequence

from app.agents.contracts.enums.agent_type import AgentType
from app.agents.contracts.enums.run_status import RunStatus
from app.agents.contracts.enums.task_status import TaskStatus
from app.agents.contracts.memory import ToolCallRecord
from app.agents.contracts.output.outcome import SubTaskError, SubTaskOutcome
from app.agents.contracts.output.result import AgentRunResult
from app.agents.master.memory_candidates import build_memory_candidates

"""
Agent 中文名
"""
_AGENT_LABELS: dict[AgentType, str] = {
    AgentType.RISK_ANALYSIS: "风险分析",
    AgentType.SUMMARY: "变更摘要",
    AgentType.ROOT_CAUSE: "根因分析",
    AgentType.CASE_GENERATION: "用例生成",
}


def determine_status(outcomes: Sequence[SubTaskOutcome]) -> RunStatus:
    """
    判定运行状态

    参数：
        outcomes: 子任务结果

    返回：
        RunStatus: 运行状态
    """
    if not outcomes:
        return RunStatus.FAILED
    success_count = sum(1 for outcome in outcomes if outcome.status is TaskStatus.SUCCESS)
    if success_count == len(outcomes):
        return RunStatus.SUCCESS
    if success_count > 0:
        return RunStatus.PARTIAL
    return RunStatus.FAILED


def build_summary(outcomes: Sequence[SubTaskOutcome], status: RunStatus) -> str:
    """
    生成确定性摘要

    参数：
        outcomes: 子任务结果
        status: 运行状态

    返回：
        str: 摘要文本
    """
    if not outcomes:
        return "未执行任何任务"
    success = [outcome for outcome in outcomes if outcome.status is TaskStatus.SUCCESS]
    failed = [outcome for outcome in outcomes if outcome.status is TaskStatus.FAILED]
    skipped = [outcome for outcome in outcomes if outcome.status is TaskStatus.SKIPPED]
    if status is RunStatus.SUCCESS:
        labels = "、".join(_AGENT_LABELS[outcome.agent_type] for outcome in success)
        return f"已完成 {len(success)} 项分析：{labels}"
    if status is RunStatus.PARTIAL:
        return f"部分完成：成功 {len(success)} 项，失败 {len(failed)} 项，跳过 {len(skipped)} 项"
    return f"分析失败：成功 {len(success)} 项，失败 {len(failed)} 项，跳过 {len(skipped)} 项"


def collect_errors(outcomes: Sequence[SubTaskOutcome]) -> list[SubTaskError]:
    """
    收集错误

    参数：
        outcomes: 子任务结果

    返回：
        list[SubTaskError]: 错误列表
    """
    return [outcome.error for outcome in outcomes if outcome.error is not None]


def build_result(
    *,
    run_id: str,
    session_id: str,
    intents: Sequence[AgentType],
    outcomes: Sequence[SubTaskOutcome],
    elapsed_ms: int,
    model_version: str | None,
    tool_calls: Sequence[ToolCallRecord] = (),
    changed_files: Sequence[str] = (),
) -> AgentRunResult:
    """
    汇总为运行结果

    参数：
        run_id: 编排运行 ID
        session_id: 会话 ID
        intents: 意图列表
        outcomes: 子任务结果
        elapsed_ms: 总耗时(毫秒)
        model_version: LLM 模型版本
        tool_calls: 工具调用留痕
        changed_files: 本次变更文件

    返回：
        AgentRunResult: 运行结果
    """
    status = determine_status(outcomes)
    return AgentRunResult(
        run_id=run_id,
        session_id=session_id,
        status=status,
        summary=build_summary(outcomes, status),
        intents=list(intents),
        results=list(outcomes),
        errors=collect_errors(outcomes),
        memory_candidates=build_memory_candidates(outcomes, changed_files),
        tool_calls=list(tool_calls),
        elapsed_ms=elapsed_ms,
        model_version=model_version,
    )
