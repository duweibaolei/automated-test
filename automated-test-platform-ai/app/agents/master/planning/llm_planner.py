"""
LLM 任务计划
多意图时调用 LLM 安排执行顺序与依赖（depends_on），输出经结构、引用与无环校验；
任一环节失败自动降级为规则计划，保证编排总能产出可用 TaskPlan。

@Author ByDWL
"""

from typing import Any

from loguru import logger

from app.agents.contracts.context import AgentContext
from app.agents.contracts.enums.agent_type import AgentType
from app.agents.contracts.input.request import AgentRunRequest
from app.agents.contracts.output.plan import SubTask, TaskPlan
from app.agents.master.planning.planner import build_plan
from app.agents.master.planning.rule_planner import RuleTaskPlanner
from app.clients.llm import LLMClient
from app.prompts.agent.plan import PLAN_SYSTEM_PROMPT, PLAN_USER_PROMPT
from app.utils.json_extract import extract_json_object


class LlmTaskPlanner:
    """
    LLM 任务计划
    """

    def __init__(self, llm_client: LLMClient, rule_planner: RuleTaskPlanner | None = None) -> None:
        """
        初始化 LLM 任务计划

        参数：
            llm_client: LLM 客户端
            rule_planner: 降级用规则计划（缺省按参数构造）
        """
        self._llm_client = llm_client
        self._rule_planner = rule_planner or RuleTaskPlanner()

    async def build(
        self,
        intents: list[AgentType],
        request: AgentRunRequest,
        context: AgentContext,
    ) -> TaskPlan:
        """
        生成任务计划
        LLM 分支成功时返回按 LLM 顺序排列且填充 depends_on 的计划；
        单意图、LLM 失败或校验不通过时降级为规则计划。

        参数：
            intents: 已识别的意图集合（调用方已去重）
            request: 编排请求
            context: 短期上下文

        返回：
            TaskPlan: 任务计划
        """
        deduped = list(dict.fromkeys(intents))
        if len(deduped) <= 1:
            return await self._rule_planner.build(deduped, request, context)
        plan = await self._plan_with_llm(deduped, request, context)
        if plan is not None:
            return plan
        return await self._rule_planner.build(deduped, request, context)

    async def _plan_with_llm(
        self,
        intents: list[AgentType],
        request: AgentRunRequest,
        context: AgentContext,
    ) -> TaskPlan | None:
        """
        调用 LLM 生成带依赖的计划

        参数：
            intents: 去重后的意图集合
            request: 编排请求
            context: 短期上下文

        返回：
            TaskPlan | None: 校验通过的 DAG 计划；失败返回 None 触发降级
        """
        prompt = PLAN_USER_PROMPT.format(
            text=request.text.strip() or "（无文本输入）",
            intents=", ".join(agent.value for agent in intents),
        )
        try:
            raw = await self._llm_client.generate(prompt, PLAN_SYSTEM_PROMPT)
        except Exception as exc:
            logger.warning("LLM 计划生成调用失败，降级为规则计划 | {}", exc)
            return None
        if not raw:
            return None
        payload = extract_json_object(raw)
        if payload is None:
            logger.warning("LLM 计划输出无法解析为 JSON，降级为规则计划")
            return None
        order = _parse_order(payload, intents)
        if order is None:
            logger.warning("LLM 计划校验不通过，降级为规则计划")
            return None
        return _apply_order(build_plan(intents, request, context), order)


def _parse_order(
    payload: dict[str, Any],
    intents: list[AgentType],
) -> tuple[list[AgentType], dict[AgentType, set[AgentType]]] | None:
    """
    解析并校验 LLM 给出的执行顺序与依赖

    参数：
        payload: LLM 输出的 JSON 对象
        intents: 去重后的意图集合

    返回：
        tuple | None: 执行顺序与依赖表；校验不通过返回 None
    """
    tasks = payload.get("tasks")
    if not isinstance(tasks, list):
        return None
    expected = set(intents)
    ordered: list[AgentType] = []
    deps: dict[AgentType, set[AgentType]] = {}
    for item in tasks:
        if not isinstance(item, dict):
            return None
        agent_type = item.get("agent_type")
        if not isinstance(agent_type, str) or agent_type not in expected:
            return None
        parsed_type = AgentType(agent_type)
        if parsed_type in ordered:
            return None
        raw_deps = item.get("depends_on", [])
        if not isinstance(raw_deps, list):
            return None
        task_deps: set[AgentType] = set()
        for dep in raw_deps:
            if not isinstance(dep, str) or dep not in expected:
                return None
            task_deps.add(AgentType(dep))
        ordered.append(parsed_type)
        deps[parsed_type] = task_deps
    if len(ordered) != len(intents) or _has_cycle(ordered, deps):
        return None
    return ordered, deps


def _has_cycle(ordered: list[AgentType], deps: dict[AgentType, set[AgentType]]) -> bool:
    """
    检查依赖是否成环
    按 Kahn 算法逐层剥离入度为零的节点，无法剥离完全即存在环。

    参数：
        ordered: 执行顺序
        deps: 各能力的依赖集合

    返回：
        bool: 是否存在环
    """
    resolved: set[AgentType] = set()
    pending = list(ordered)
    while pending:
        ready = [agent for agent in pending if all(dep in resolved for dep in deps[agent])]
        if not ready:
            return True
        resolved.update(ready)
        pending = [agent for agent in pending if agent not in ready]
    return False


def _apply_order(
    base: TaskPlan,
    order: tuple[list[AgentType], dict[AgentType, set[AgentType]]],
) -> TaskPlan:
    """
    按校验通过的顺序重排任务并填充 depends_on

    参数：
        base: 规则计划（含入参补槽与缺参检测结果）
        order: LLM 校验通过的执行顺序与依赖表

    返回：
        TaskPlan: 重排后的 DAG 计划
    """
    ordered, deps = order
    by_type: dict[AgentType, SubTask] = {task.agent_type: task for task in base.tasks}
    tasks: list[SubTask] = []
    for agent in ordered:
        task = by_type[agent]
        dep_ids = sorted(by_type[dep].task_id for dep in deps.get(agent, set()))
        tasks.append(task.model_copy(update={"depends_on": dep_ids}))
    return TaskPlan(session_id=base.session_id, tasks=tasks)
