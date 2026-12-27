"""
总 Agent 执行辅助函数

@Author ByDWL
"""

import uuid
from collections.abc import Callable, Sequence
from typing import Any

from app.agents.contracts.context import ContextUpdate
from app.agents.contracts.enums.agent_type import AgentType
from app.agents.contracts.enums.run_status import RunStatus
from app.agents.contracts.input.request import AgentRunRequest
from app.agents.contracts.output.outcome import SubTaskError
from app.agents.contracts.output.plan import TaskPlan
from app.agents.contracts.output.result import AgentRunResult
from app.agents.ports.storage.context_store import ShortTermContextStorePort
from app.agents.ports.storage.run_store import RunStorePort
from app.core.constants.prompts import RUN_ID_PREFIX
from app.utils.timing import elapsed_ms


def generate_run_id() -> str:
    """
    生成编排运行 ID

    返回：
        str: run_ 前缀的 36 位 ID
    """
    return f"{RUN_ID_PREFIX}{uuid.uuid4().hex}"


def plan_changed_files(plan: TaskPlan) -> list[str]:
    """
    提取计划中已解析的变更文件

    参数：
        plan: 任务计划

    返回：
        list[str]: 变更文件，计划中无相关入参时为空
    """
    for task in plan.tasks:
        files = getattr(task.inputs, "changed_files", None)
        if files:
            return list(files)
    return []


def collect_resolved_inputs(plan: TaskPlan) -> dict[str, Any]:
    """
    汇总本次解析出的入参

    参数：
        plan: 任务计划

    返回：
        dict[str, Any]: camelCase 入参（去掉空值与判别字段）
    """
    resolved: dict[str, Any] = {}
    for task in plan.tasks:
        for key, value in task.inputs.model_dump(by_alias=True).items():
            if key == "agentType" or value in ("", None, []):
                continue
            resolved[key] = value
    return resolved


async def persist_run(
    context_store: ShortTermContextStorePort,
    run_store: RunStorePort,
    request: AgentRunRequest,
    result: AgentRunResult,
    plan: TaskPlan | None,
    intents: Sequence[AgentType],
) -> None:
    """
    回写上下文与运行记录

    参数：
        context_store: 短期上下文存储
        run_store: 运行态存储
        request: 编排请求
        result: 运行结果
        plan: 任务计划，未识别意图时为 None
        intents: 本次识别出的意图
    """
    resolved_inputs = collect_resolved_inputs(plan) if plan is not None else {}
    await context_store.save(
        ContextUpdate(
            session_id=request.session_id,
            user_text=request.text,
            agent_summary=result.summary,
            resolved_inputs=resolved_inputs,
            resolved_intents=list(intents),
        )
    )
    await run_store.complete(result)


def build_no_intent_result(
    *,
    run_id: str,
    session_id: str,
    started: float,
    clock: Callable[[], float],
    model_version: str | None,
) -> AgentRunResult:
    """
    构造未识别意图时的失败结果

    摘要与错误信息返回可读提示，引导用户补充需求或显式传入 intents；
    错误码保持 no_intent，供调用方按协议分流

    参数：
        run_id: 编排运行 ID
        session_id: 会话 ID
        started: 起始时间
        clock: 时钟
        model_version: LLM 模型版本

    返回：
        AgentRunResult: 运行结果
    """
    readable_hint = "无法识别意图，请补充需求描述或显式传入 intents（风险分析/摘要/根因分析/用例生成）"
    return AgentRunResult(
        run_id=run_id,
        session_id=session_id,
        status=RunStatus.FAILED,
        summary=readable_hint,
        errors=[SubTaskError(code="no_intent", message=readable_hint, retryable=False)],
        elapsed_ms=elapsed_ms(started, clock),
        model_version=model_version,
    )
