"""
任务计划生成器
纯函数：intent 集合 + 请求 + 上下文 → 子任务计划；本次缺失的必填项按字段从上下文
上次已解析入参补槽，必填项与 contracts 共用同一张表。

@Author ByDWL
"""

from collections.abc import Sequence

from app.agents.contracts.context import AgentContext
from app.agents.contracts.enums.agent_type import AgentType
from app.agents.contracts.input.request import AgentRunRequest
from app.agents.contracts.input.required_inputs import REQUIRED_INPUTS
from app.agents.contracts.output.plan import SubTask, TaskInput, TaskPlan
from app.agents.contracts.tasks.case_generation import CaseGenerationTaskInput
from app.agents.contracts.tasks.risk import RiskTaskInput
from app.agents.contracts.tasks.root_cause import RootCauseTaskInput
from app.agents.contracts.tasks.summary import SummaryTaskInput


def build_plan(intents: Sequence[AgentType], request: AgentRunRequest, context: AgentContext) -> TaskPlan:
    """
    生成任务计划

    参数：
        intents: 意图集合（调用方已去重）
        request: 编排请求
        context: 短期上下文

    返回：
        TaskPlan: 任务计划
    """
    tasks: list[SubTask] = []
    for index, agent_type in enumerate(dict.fromkeys(intents)):
        task_input = _build_input(agent_type, request, context)
        missing = [name for name in REQUIRED_INPUTS[agent_type] if _is_missing(task_input, name)]
        tasks.append(
            SubTask(
                task_id=f"{agent_type.value}-{index}",
                agent_type=agent_type,
                inputs=task_input,
                missing_inputs=missing,
            )
        )
    return TaskPlan(session_id=request.session_id, tasks=tasks)


def _build_input(agent_type: AgentType, request: AgentRunRequest, context: AgentContext) -> TaskInput:
    """
    按 Agent 类型构造强类型入参
    本次请求缺字段时逐项回落到上下文上次已解析入参，本次显式值优先。

    参数：
        agent_type: Agent 类型
        request: 编排请求
        context: 短期上下文

    返回：
        TaskInput: 子任务入参
    """
    changed_files = _resolve_files(request.changed_files, context)
    if agent_type is AgentType.RISK_ANALYSIS:
        return RiskTaskInput(
            changed_files=changed_files,
            change_description=_resolve_text(request.change_description, context, "changeDescription"),
        )
    if agent_type is AgentType.SUMMARY:
        return SummaryTaskInput(
            changed_files=changed_files,
            diff_content=_resolve_text(request.diff_content, context, "diffContent"),
        )
    if agent_type is AgentType.ROOT_CAUSE:
        return RootCauseTaskInput(
            case_name=_resolve_text(request.case_name, context, "caseName"),
            error_message=_resolve_text(request.error_message, context, "errorMessage"),
            execution_log=_resolve_text(request.execution_log, context, "executionLog"),
        )
    return CaseGenerationTaskInput(
        page_url=_resolve_text(request.page_url, context, "pageUrl"),
        page_description=_resolve_text(request.page_description, context, "pageDescription"),
        requirement=_resolve_text(request.requirement, context, "requirement"),
    )


def _is_missing(task_input: TaskInput, name: str) -> bool:
    """
    判断必填参数是否缺失

    参数：
        task_input: 子任务入参
        name: 必填参数名（camelCase）

    返回：
        bool: 是否缺失
    """
    value = task_input.model_dump(by_alias=True).get(name)
    if isinstance(value, str):
        return not value.strip()
    if isinstance(value, list):
        return not value
    return value is None


def _resolve_text(value: str, context: AgentContext, key: str) -> str:
    """
    文本字段补槽

    参数：
        value: 本次请求值
        context: 短期上下文
        key: camelCase 字段名

    返回：
        str: 本次值优先，缺失时用上下文中的字符串
    """
    if value.strip():
        return value
    fallback = context.last_inputs.get(key)
    return fallback if isinstance(fallback, str) else ""


def _resolve_files(files: list[str], context: AgentContext) -> list[str]:
    """
    变更文件列表补槽

    参数：
        files: 本次请求的变更文件
        context: 短期上下文

    返回：
        list[str]: 变更文件列表，类型不符时返回空列表
    """
    if files:
        return list(files)
    raw = context.last_inputs.get("changedFiles")
    if not isinstance(raw, list):
        return []
    resolved = [item for item in raw if isinstance(item, str)]
    if len(resolved) != len(raw):
        return []
    return resolved
