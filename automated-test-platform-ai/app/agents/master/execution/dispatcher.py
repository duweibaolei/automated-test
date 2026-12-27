"""
子任务调度器
跳过缺参任务、按 depends_on 拓扑分层执行（层内并行、层间串行）、单任务超时、
可重试错误重试一次；依赖未成功的下游任务直接标记失败不再执行；
分层遇到环等异常时回退为整体并行。异常统一转成 SubTaskError，不向总 Agent 抛出。
超时、TaskRunner 与时钟均可注入。

@Author ByDWL
"""

import asyncio
import time
from collections.abc import Callable, Mapping

from app.agents.contracts.context import AgentExecutionContext
from app.agents.contracts.enums.agent_type import AgentType
from app.agents.contracts.enums.task_status import TaskStatus
from app.agents.contracts.output.outcome import SubTaskOutcome
from app.agents.contracts.output.plan import SubTask, TaskPlan
from app.agents.master.execution.layers import layer_tasks
from app.agents.master.execution.outcomes import (
    error_code,
    failed_outcome,
    is_retryable_error,
    skipped_outcome,
)
from app.agents.master.execution.task_runner import AsyncioTaskRunner, TaskRunner
from app.agents.ports.sub_agent import SubAgentPort
from app.core.constants.agent import (
    DEFAULT_AGENT_MAX_RETRIES,
    DEFAULT_AGENT_MIN_RETRY_BUDGET_SECONDS,
    DEFAULT_AGENT_RETRY_INTERVAL_SECONDS,
    DEFAULT_AGENT_TASK_TIMEOUT_SECONDS,
    DEFAULT_AGENT_TOTAL_TIMEOUT_SECONDS,
)


class Dispatcher:
    """
    子任务调度器
    """

    def __init__(
        self,
        agents: Mapping[AgentType, SubAgentPort],
        runner: TaskRunner | None = None,
        clock: Callable[[], float] = time.monotonic,
        task_timeout_seconds: float = DEFAULT_AGENT_TASK_TIMEOUT_SECONDS,
        total_timeout_seconds: float = DEFAULT_AGENT_TOTAL_TIMEOUT_SECONDS,
        retry_interval_seconds: float = DEFAULT_AGENT_RETRY_INTERVAL_SECONDS,
    ) -> None:
        """
        初始化调度器

        参数：
            agents: Agent 类型到子 Agent 的映射
            runner: 任务执行器
            clock: 时钟（可注入）
            task_timeout_seconds: 单任务超时(秒)
            total_timeout_seconds: 总体预算(秒)
            retry_interval_seconds: 重试间隔(秒)
        """
        self._agents = agents
        self._runner = runner or AsyncioTaskRunner()
        self._clock = clock
        self._task_timeout_seconds = task_timeout_seconds
        self._total_timeout_seconds = total_timeout_seconds
        self._retry_interval_seconds = retry_interval_seconds

    async def dispatch(self, plan: TaskPlan, ctx: AgentExecutionContext) -> list[SubTaskOutcome]:
        """
        调度全部子任务
        先分流跳过与未注册任务，再把可运行任务按 depends_on 拓扑分层，
        层内并行执行、层间串行；依赖未成功的任务标记失败不再执行。

        参数：
            plan: 任务计划
            ctx: 执行上下文

        返回：
            list[SubTaskOutcome]: 子任务结果
        """
        deadline = self._clock() + self._total_timeout_seconds
        deferred, runnable = self._partition_tasks(plan)
        if not runnable:
            return deferred

        # 已终结任务的初始状态表：跳过与未注册视为未成功，供依赖检查使用
        status_by_id: dict[str, TaskStatus] = {outcome.task_id: outcome.status for outcome in deferred}
        results: list[SubTaskOutcome] = []
        for layer in layer_tasks(runnable):
            layer_outcomes = await self._run_layer(layer, ctx, deadline, status_by_id)
            for outcome in layer_outcomes:
                status_by_id[outcome.task_id] = outcome.status
            results.extend(layer_outcomes)
        return deferred + results

    def _partition_tasks(self, plan: TaskPlan) -> tuple[list[SubTaskOutcome], list[SubTask]]:
        """分流跳过与未注册任务，返回已终结结果与可运行任务。"""
        deferred: list[SubTaskOutcome] = []
        runnable: list[SubTask] = []
        for task in plan.tasks:
            if task.missing_inputs:
                deferred.append(skipped_outcome(task))
            elif task.agent_type not in self._agents:
                deferred.append(
                    failed_outcome(
                        task,
                        "agent_not_registered",
                        f"未注册 {task.agent_type.value} 对应的 Agent",
                        False,
                        0,
                    )
                )
            else:
                runnable.append(task)
        return deferred, runnable

    async def _run_layer(
        self,
        layer: list[SubTask],
        ctx: AgentExecutionContext,
        deadline: float,
        status_by_id: dict[str, TaskStatus],
    ) -> list[SubTaskOutcome]:
        """
        执行单层任务并构造依赖失败结果

        参数：
            layer: 同一拓扑层的任务
            ctx: 执行上下文
            deadline: 总预算截止时间
            status_by_id: 已终结任务状态表

        返回：
            list[SubTaskOutcome]: 本层结果
        """
        outcomes: list[SubTaskOutcome] = []
        ready: list[SubTask] = []
        for task in layer:
            failed_deps = [
                dep for dep in task.depends_on if status_by_id.get(dep, TaskStatus.FAILED) is not TaskStatus.SUCCESS
            ]
            if failed_deps:
                outcomes.append(
                    failed_outcome(
                        task,
                        "dependency_failed",
                        f"依赖的子任务未成功：{', '.join(failed_deps)}",
                        False,
                        0,
                    )
                )
            else:
                ready.append(task)
        outcomes.extend(await asyncio.gather(*(self._run_one(task, ctx, deadline) for task in ready)))
        return outcomes

    async def _run_one(self, task: SubTask, ctx: AgentExecutionContext, deadline: float) -> SubTaskOutcome:
        """
        执行单个子任务（含一次可重试）

        参数：
            task: 子任务
            ctx: 执行上下文
            deadline: 总预算截止时间

        返回：
            SubTaskOutcome: 子任务结果
        """
        agent = self._agents[task.agent_type]
        attempts = 0
        while True:
            remaining = max(0.0, deadline - self._clock())
            if remaining <= DEFAULT_AGENT_MIN_RETRY_BUDGET_SECONDS:
                return failed_outcome(
                    task,
                    "subtask_timeout",
                    "总预算已耗尽，未执行子任务",
                    False,
                    attempts,
                )
            timeout_seconds = min(self._task_timeout_seconds, remaining)
            try:
                outcome = await self._runner.run(agent, task, ctx, timeout_seconds)
            except Exception as exc:
                retryable = is_retryable_error(exc)
                can_retry = (
                    retryable
                    and attempts < DEFAULT_AGENT_MAX_RETRIES
                    and deadline - self._clock() - self._retry_interval_seconds > DEFAULT_AGENT_MIN_RETRY_BUDGET_SECONDS
                )
                if can_retry:
                    attempts += 1
                    if self._retry_interval_seconds > 0:
                        await asyncio.sleep(self._retry_interval_seconds)
                    continue
                return failed_outcome(task, error_code(exc), str(exc), False, attempts)
            return outcome.model_copy(update={"retry_count": attempts})
