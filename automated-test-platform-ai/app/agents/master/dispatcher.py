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
from app.agents.contracts.outcome import SubTaskError, SubTaskOutcome
from app.agents.contracts.plan import SubTask, TaskPlan
from app.agents.master.task_runner import AsyncioTaskRunner, TaskRunner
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
        deferred: list[SubTaskOutcome] = []
        runnable: list[SubTask] = []
        for task in plan.tasks:
            if task.missing_inputs:
                deferred.append(_skipped(task))
            elif task.agent_type not in self._agents:
                deferred.append(
                    _failed(
                        task,
                        "agent_not_registered",
                        f"未注册 {task.agent_type.value} 对应的 Agent",
                        False,
                        0,
                    )
                )
            else:
                runnable.append(task)

        if not runnable:
            return deferred

        # 已终结任务的初始状态表：跳过与未注册视为未成功，供依赖检查使用
        status_by_id: dict[str, TaskStatus] = {outcome.task_id: outcome.status for outcome in deferred}
        results: list[SubTaskOutcome] = []
        for layer in _layer_tasks(runnable):
            ready: list[SubTask] = []
            for task in layer:
                failed_deps = [
                    dep
                    for dep in task.depends_on
                    if status_by_id.get(dep, TaskStatus.FAILED) is not TaskStatus.SUCCESS
                ]
                if failed_deps:
                    results.append(
                        _failed(
                            task,
                            "dependency_failed",
                            f"依赖的子任务未成功：{', '.join(failed_deps)}",
                            False,
                            0,
                        )
                    )
                else:
                    ready.append(task)
            for outcome in await asyncio.gather(*(self._run_one(task, ctx, deadline) for task in ready)):
                status_by_id[outcome.task_id] = outcome.status
                results.append(outcome)
        return deferred + results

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
                return _failed(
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
                retryable = _is_retryable(exc)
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
                return _failed(task, _error_code(exc), str(exc), False, attempts)
            return outcome.model_copy(update={"retry_count": attempts})


def _layer_tasks(tasks: list[SubTask]) -> list[list[SubTask]]:
    """
    按 depends_on 把可运行任务分成拓扑层
    只用可运行任务之间的依赖分层；指向已跳过、未注册或不存在任务的依赖
    按已终结处理（由依赖检查统一判定失败）。分层遇到环时回退为整体并行。

    参数：
        tasks: 可运行任务列表

    返回：
        list[list[SubTask]]: 依层排序的任务组
    """
    runnable_ids = {task.task_id for task in tasks}
    deps_of = {
        task.task_id: [dep for dep in task.depends_on if dep in runnable_ids]
        for task in tasks
    }
    layers: list[list[SubTask]] = []
    resolved: set[str] = set()
    pending = list(tasks)
    while pending:
        ready = [task for task in pending if all(dep in resolved for dep in deps_of[task.task_id])]
        if not ready:
            return [tasks]
        layers.append(ready)
        resolved.update(task.task_id for task in ready)
        pending = [task for task in pending if task.task_id not in resolved]
    return layers


def _is_retryable(exc: BaseException) -> bool:
    """
    是否可重试（超时与传输层异常）

    参数：
        exc: 异常

    返回：
        bool: 是否可重试
    """
    return isinstance(exc, OSError)


def _error_code(exc: BaseException) -> str:
    """
    映射异常为字符串错误码

    参数：
        exc: 异常

    返回：
        str: 错误码
    """
    if isinstance(exc, TimeoutError):
        return "subtask_timeout"
    if isinstance(exc, OSError):
        return "subtask_transport_error"
    if isinstance(exc, TypeError):
        return "unexpected_inputs"
    return "subtask_failed"


def _skipped(task: SubTask) -> SubTaskOutcome:
    """
    构造跳过结果

    参数：
        task: 子任务

    返回：
        SubTaskOutcome: 跳过结果
    """
    missing = ", ".join(task.missing_inputs)
    return SubTaskOutcome(
        task_id=task.task_id,
        agent_type=task.agent_type,
        status=TaskStatus.SKIPPED,
        error=SubTaskError(code="missing_inputs", message=f"缺少必填参数：{missing}", retryable=False),
    )


def _failed(
    task: SubTask,
    code: str,
    message: str,
    retryable: bool,
    retry_count: int,
) -> SubTaskOutcome:
    """
    构造失败结果

    参数：
        task: 子任务
        code: 错误码
        message: 错误信息
        retryable: 是否可重试
        retry_count: 重试次数

    返回：
        SubTaskOutcome: 失败结果
    """
    return SubTaskOutcome(
        task_id=task.task_id,
        agent_type=task.agent_type,
        status=TaskStatus.FAILED,
        error=SubTaskError(code=code, message=message, retryable=retryable),
        retry_count=retry_count,
    )
