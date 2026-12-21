"""
总 Agent
只串流程：加载上下文 → 识别意图 → 生成计划 → 调度执行 → 汇总 → 回写上下文与运行记录。
runId 由调用方提供或由 AI 生成，并作为幂等键防止重复编排。

@Author ByDWL
"""

import asyncio
import time
from collections.abc import Callable, Mapping, Sequence

from app.agents.contracts.context import AgentExecutionContext, ContextUpdate
from app.agents.contracts.enums.agent_type import AgentType
from app.agents.contracts.enums.run_status import RunStatus
from app.agents.contracts.plan import TaskPlan
from app.agents.contracts.request import AgentRunRequest
from app.agents.contracts.result import AgentRunAccepted, AgentRunResult
from app.agents.master.aggregator import build_result
from app.agents.master.dispatcher import Dispatcher
from app.agents.master.execution_support import (
    build_no_intent_result,
    collect_resolved_inputs,
    generate_run_id,
    plan_changed_files,
)
from app.agents.master.planner import build_plan
from app.agents.master.planning.ports import TaskPlannerPort
from app.agents.ports.context_store import ShortTermContextStorePort
from app.agents.ports.intent_resolver import IntentResolverPort
from app.agents.ports.run_store import RunStorePort
from app.agents.ports.sub_agent import SubAgentPort
from app.core.constants.agent import (
    DEFAULT_AGENT_RETRY_INTERVAL_SECONDS,
    DEFAULT_AGENT_TASK_TIMEOUT_SECONDS,
    DEFAULT_AGENT_TOTAL_TIMEOUT_SECONDS,
)
from app.utils.timing import elapsed_ms


class MasterAgent:
    """
    总 Agent
    """

    def __init__(
        self,
        *,
        intent_resolver: IntentResolverPort,
        agents: Mapping[AgentType, SubAgentPort],
        context_store: ShortTermContextStorePort,
        run_store: RunStorePort,
        dispatcher: Dispatcher | None = None,
        task_planner: TaskPlannerPort | None = None,
        model_version: str | None = None,
        clock: Callable[[], float] = time.monotonic,
        task_timeout_seconds: float = DEFAULT_AGENT_TASK_TIMEOUT_SECONDS,
        total_timeout_seconds: float = DEFAULT_AGENT_TOTAL_TIMEOUT_SECONDS,
        retry_interval_seconds: float = DEFAULT_AGENT_RETRY_INTERVAL_SECONDS,
    ) -> None:
        """
        初始化总 Agent

        参数：
            intent_resolver: 意图识别
            agents: Agent 类型到子 Agent 的映射
            context_store: 短期上下文存储
            run_store: 运行态存储
            dispatcher: 调度器（缺省按参数构造）
            task_planner: 任务计划生成（缺省用规则纯函数，LLM 分支由装配点注入）
            model_version: LLM 模型版本
            clock: 时钟（可注入）
            task_timeout_seconds: 单任务超时(秒)
            total_timeout_seconds: 总体预算(秒)
            retry_interval_seconds: 重试间隔(秒)
        """
        self._intent_resolver = intent_resolver
        self._context_store = context_store
        self._run_store = run_store
        self._task_planner = task_planner
        self._model_version = model_version
        self._clock = clock
        self._dispatcher = dispatcher or Dispatcher(
            agents=agents,
            clock=clock,
            task_timeout_seconds=task_timeout_seconds,
            total_timeout_seconds=total_timeout_seconds,
            retry_interval_seconds=retry_interval_seconds,
        )
        self._background: set[asyncio.Task[AgentRunResult]] = set()

    async def run(self, request: AgentRunRequest) -> AgentRunResult:
        """
        同步编排

        参数：
            request: 编排请求

        返回：
            AgentRunResult: 运行结果
        """
        run_id = request.run_id.strip() or generate_run_id()
        return await self._execute(request, run_id)

    async def submit(self, request: AgentRunRequest) -> AgentRunAccepted:
        """
        异步编排（runId 幂等）

        参数：
            request: 编排请求

        返回：
            AgentRunAccepted: 受理结果
        """
        run_id = request.run_id.strip() or generate_run_id()
        created = await self._run_store.create_if_absent(run_id)
        if not created:
            existing = await self._run_store.get(run_id)
            if existing is not None:
                return AgentRunAccepted(run_id=run_id, status=existing.status)
            created = await self._run_store.create_if_absent(run_id)
            if not created:
                return AgentRunAccepted(run_id=run_id, status=RunStatus.RUNNING)

        task = asyncio.create_task(self._execute(request, run_id))
        self._background.add(task)
        task.add_done_callback(lambda _: self._background.discard(task))
        return AgentRunAccepted(run_id=run_id, status=RunStatus.RUNNING)

    async def get_run(self, run_id: str) -> AgentRunResult | None:
        """
        查询运行结果

        参数：
            run_id: 编排运行 ID

        返回：
            AgentRunResult | None: 运行结果
        """
        return await self._run_store.get(run_id)

    async def _execute(self, request: AgentRunRequest, run_id: str) -> AgentRunResult:
        """
        执行一次编排

        参数：
            request: 编排请求
            run_id: 编排运行 ID

        返回：
            AgentRunResult: 运行结果
        """
        started = self._clock()
        context = await self._context_store.load(request.session_id)
        detection = await self._intent_resolver.resolve(request, context)
        if not detection.intents:
            result = build_no_intent_result(
                run_id=run_id,
                session_id=request.session_id,
                started=started,
                clock=self._clock,
                model_version=self._model_version,
            )
            await self._persist(request, result, None, detection.intents)
            return result

        if self._task_planner is not None:
            plan = await self._task_planner.build(list(detection.intents), request, context)
        else:
            plan = build_plan(detection.intents, request, context)
        exec_ctx = AgentExecutionContext(session_id=request.session_id, context=context)
        outcomes = await self._dispatcher.dispatch(plan, exec_ctx)
        result = build_result(
            run_id=run_id,
            session_id=request.session_id,
            intents=detection.intents,
            outcomes=outcomes,
            elapsed_ms=elapsed_ms(started, self._clock),
            model_version=self._model_version,
            changed_files=plan_changed_files(plan),
        )
        await self._persist(request, result, plan, detection.intents)
        return result

    async def _persist(
        self,
        request: AgentRunRequest,
        result: AgentRunResult,
        plan: TaskPlan | None,
        intents: Sequence[AgentType],
    ) -> None:
        """
        回写上下文与运行记录

        参数：
            request: 编排请求
            result: 运行结果
            plan: 任务计划，未识别意图时为 None
            intents: 本次识别出的意图
        """
        resolved_inputs = collect_resolved_inputs(plan) if plan is not None else {}
        await self._context_store.save(
            ContextUpdate(
                session_id=request.session_id,
                user_text=request.text,
                agent_summary=result.summary,
                resolved_inputs=resolved_inputs,
                resolved_intents=list(intents),
            )
        )
        await self._run_store.complete(result)
