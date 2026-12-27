"""
调度器测试
<p>
使用可注入的 TaskRunner 与固定时钟，验证跳过、重试、不可重试分支与超时预算，
不做墙钟断言。
</p>

@Author ByDWL
"""

from typing import Any

from app.agents.contracts.context import AgentExecutionContext
from app.agents.contracts.enums.agent_type import AgentType
from app.agents.contracts.enums.task_status import TaskStatus
from app.agents.contracts.output.outcome import SubTaskOutcome
from app.agents.contracts.output.plan import SubTask, TaskPlan
from app.agents.contracts.tasks.risk import RiskTaskInput
from app.agents.contracts.tasks.summary import SummaryTaskInput
from app.agents.master.execution.dispatcher import Dispatcher
from app.models.enums.analysis.risk_level import RiskLevel
from app.models.risk.result import RiskAssessmentResult


class _FakeRunner:
    """
    可编程执行器
    """

    def __init__(self, results: list[SubTaskOutcome | Exception]) -> None:
        self._results = results
        self.calls = 0
        self.timeouts: list[float] = []

    async def run(
        self,
        agent: Any,
        task: SubTask,
        ctx: AgentExecutionContext,
        timeout_seconds: float,
    ) -> SubTaskOutcome:
        self.calls += 1
        self.timeouts.append(timeout_seconds)
        item = self._results.pop(0)
        if isinstance(item, Exception):
            raise item
        return item


class _SequenceClock:
    """
    按序列返回时间的时钟，用于模拟预算耗尽
    """

    def __init__(self, values: list[float]) -> None:
        self._values = list(values)
        self._last = values[-1]

    def __call__(self) -> float:
        return self._values.pop(0) if self._values else self._last


def _success(agent_type: AgentType) -> SubTaskOutcome:
    result = RiskAssessmentResult(
        risk_level=RiskLevel.LOW,
        risk_factors=[],
        recommendation="r",
        affected_areas=[],
    )
    return SubTaskOutcome(
        task_id=f"{agent_type.value}-0",
        agent_type=agent_type,
        status=TaskStatus.SUCCESS,
        result=result,
    )


def _risk_task(missing_inputs: list[str] | None = None) -> SubTask:
    return SubTask(
        task_id="risk_analysis-0",
        agent_type=AgentType.RISK_ANALYSIS,
        inputs=RiskTaskInput(changed_files=["a.java"]),
        missing_inputs=missing_inputs or [],
    )


def _summary_task() -> SubTask:
    return SubTask(
        task_id="summary-0",
        agent_type=AgentType.SUMMARY,
        inputs=SummaryTaskInput(changed_files=["a.java"]),
    )


class _RecordingRunner:
    """
    按序记录执行任务的执行器
    """

    def __init__(self, failing_ids: set[str] | None = None) -> None:
        self.executed: list[str] = []
        self._failing_ids = failing_ids or set()

    async def run(
        self,
        agent: Any,
        task: SubTask,
        ctx: AgentExecutionContext,
        timeout_seconds: float,
    ) -> SubTaskOutcome:
        self.executed.append(task.task_id)
        if task.task_id in self._failing_ids:
            raise ValueError("boom")
        return _success(task.agent_type).model_copy(update={"task_id": task.task_id})


class TestDispatcherLayered:
    """
    分层调度测试
    """

    def _summary_task(self, depends_on: list[str] | None = None) -> SubTask:
        """
        构造摘要任务

        参数：
            depends_on: 依赖的子任务 ID

        返回：
            SubTask: 摘要任务
        """
        return SubTask(
            task_id="summary-0",
            agent_type=AgentType.SUMMARY,
            inputs=SummaryTaskInput(changed_files=["a.java"]),
            depends_on=depends_on or [],
        )

    def _risk_task_with_deps(self, depends_on: list[str]) -> SubTask:
        """
        构造带依赖的风险任务

        参数：
            depends_on: 依赖的子任务 ID

        返回：
            SubTask: 风险任务
        """
        return SubTask(
            task_id="risk_analysis-0",
            agent_type=AgentType.RISK_ANALYSIS,
            inputs=RiskTaskInput(changed_files=["a.java"]),
            depends_on=depends_on,
        )

    async def test_layers_execute_in_dependency_order(self) -> None:
        """
        被依赖任务先执行，依赖方后执行（层间串行）
        """
        runner = _RecordingRunner()
        dispatcher = Dispatcher(
            agents={
                AgentType.RISK_ANALYSIS: object(),
                AgentType.SUMMARY: object(),
            },
            runner=runner,
            clock=lambda: 0.0,
        )
        plan = TaskPlan(
            tasks=[self._risk_task_with_deps(["summary-0"]), self._summary_task()]
        )

        outcomes = await dispatcher.dispatch(plan, AgentExecutionContext())

        assert runner.executed == ["summary-0", "risk_analysis-0"]
        assert [outcome.task_id for outcome in outcomes] == ["summary-0", "risk_analysis-0"]
        assert all(outcome.status is TaskStatus.SUCCESS for outcome in outcomes)

    async def test_dependency_failure_blocks_downstream(self) -> None:
        """
        依赖任务失败时下游标记 dependency_failed，不再执行
        """
        runner = _RecordingRunner(failing_ids={"summary-0"})
        dispatcher = Dispatcher(
            agents={
                AgentType.RISK_ANALYSIS: object(),
                AgentType.SUMMARY: object(),
            },
            runner=runner,
            clock=lambda: 0.0,
            retry_interval_seconds=0.0,
        )
        plan = TaskPlan(
            tasks=[self._risk_task_with_deps(["summary-0"]), self._summary_task()]
        )

        outcomes = await dispatcher.dispatch(plan, AgentExecutionContext())

        by_id = {outcome.task_id: outcome for outcome in outcomes}
        assert runner.executed == ["summary-0"]
        assert by_id["summary-0"].status is TaskStatus.FAILED
        assert by_id["risk_analysis-0"].status is TaskStatus.FAILED
        assert by_id["risk_analysis-0"].error is not None
        assert by_id["risk_analysis-0"].error.code == "dependency_failed"

    async def test_skipped_dependency_blocks_downstream(self) -> None:
        """
        缺参跳过的任务被依赖时，下游同样标记 dependency_failed
        """
        runner = _RecordingRunner()
        dispatcher = Dispatcher(
            agents={
                AgentType.RISK_ANALYSIS: object(),
                AgentType.SUMMARY: object(),
            },
            runner=runner,
            clock=lambda: 0.0,
        )
        plan = TaskPlan(
            tasks=[
                self._risk_task_with_deps(["risk_analysis-1"]),
                SubTask(
                    task_id="risk_analysis-1",
                    agent_type=AgentType.RISK_ANALYSIS,
                    inputs=RiskTaskInput(),
                    missing_inputs=["changedFiles"],
                ),
            ]
        )

        outcomes = await dispatcher.dispatch(plan, AgentExecutionContext())

        by_id = {outcome.task_id: outcome for outcome in outcomes}
        assert runner.executed == []
        assert by_id["risk_analysis-1"].status is TaskStatus.SKIPPED
        assert by_id["risk_analysis-0"].status is TaskStatus.FAILED
        assert by_id["risk_analysis-0"].error is not None
        assert by_id["risk_analysis-0"].error.code == "dependency_failed"

    async def test_unknown_dependency_marks_failure(self) -> None:
        """
        依赖引用不存在的任务时直接标记 dependency_failed
        """
        runner = _RecordingRunner()
        dispatcher = Dispatcher(
            agents={AgentType.RISK_ANALYSIS: object()},
            runner=runner,
            clock=lambda: 0.0,
        )
        plan = TaskPlan(tasks=[self._risk_task_with_deps(["missing-9"])])

        outcomes = await dispatcher.dispatch(plan, AgentExecutionContext())

        assert runner.executed == []
        assert outcomes[0].status is TaskStatus.FAILED
        assert outcomes[0].error is not None
        assert outcomes[0].error.code == "dependency_failed"

    async def test_cycle_falls_back_to_flat_execution(self) -> None:
        """
        依赖成环时回退为整体并行，依赖不可解析的任务标记 dependency_failed
        """
        runner = _RecordingRunner()
        dispatcher = Dispatcher(
            agents={
                AgentType.RISK_ANALYSIS: object(),
                AgentType.SUMMARY: object(),
            },
            runner=runner,
            clock=lambda: 0.0,
        )
        plan = TaskPlan(
            tasks=[
                self._summary_task(["risk_analysis-0"]),
                self._risk_task_with_deps(["summary-0"]),
            ]
        )

        outcomes = await dispatcher.dispatch(plan, AgentExecutionContext())

        assert runner.executed == []
        assert all(outcome.status is TaskStatus.FAILED for outcome in outcomes)
        assert all(outcome.error is not None and outcome.error.code == "dependency_failed" for outcome in outcomes)


class TestDispatcher:
    """
    调度器测试
    """

    async def test_skips_tasks_with_missing_inputs(self) -> None:
        """
        缺参任务标记 skipped，不进入执行器
        """
        runner = _FakeRunner([_success(AgentType.SUMMARY)])
        dispatcher = Dispatcher(
            agents={AgentType.SUMMARY: object()},
            runner=runner,
            clock=lambda: 0.0,
        )
        plan = TaskPlan(tasks=[_risk_task(["changedFiles"]), _summary_task()])

        outcomes = await dispatcher.dispatch(plan, AgentExecutionContext())

        assert [outcome.status for outcome in outcomes] == [TaskStatus.SKIPPED, TaskStatus.SUCCESS]
        assert outcomes[0].error is not None
        assert outcomes[0].error.code == "missing_inputs"
        assert runner.calls == 1

    async def test_retries_retryable_error_once(self) -> None:
        """
        传输层异常重试一次后成功
        """
        runner = _FakeRunner([OSError("reset"), _success(AgentType.RISK_ANALYSIS)])
        dispatcher = Dispatcher(
            agents={AgentType.RISK_ANALYSIS: object()},
            runner=runner,
            clock=lambda: 0.0,
            retry_interval_seconds=0.0,
        )

        outcomes = await dispatcher.dispatch(TaskPlan(tasks=[_risk_task()]), AgentExecutionContext())

        assert outcomes[0].status is TaskStatus.SUCCESS
        assert outcomes[0].retry_count == 1
        assert runner.calls == 2

    async def test_timeout_is_retryable_and_reported(self) -> None:
        """
        超时重试一次后仍失败，错误码为 subtask_timeout
        """
        runner = _FakeRunner([TimeoutError("slow"), TimeoutError("slow")])
        dispatcher = Dispatcher(
            agents={AgentType.RISK_ANALYSIS: object()},
            runner=runner,
            clock=lambda: 0.0,
            retry_interval_seconds=0.0,
        )

        outcomes = await dispatcher.dispatch(TaskPlan(tasks=[_risk_task()]), AgentExecutionContext())

        assert outcomes[0].status is TaskStatus.FAILED
        assert outcomes[0].error is not None
        assert outcomes[0].error.code == "subtask_timeout"
        assert outcomes[0].retry_count == 1
        assert runner.calls == 2

    async def test_non_retryable_error_is_not_retried(self) -> None:
        """
        非可重试错误不重试
        """
        runner = _FakeRunner([ValueError("bad")])
        dispatcher = Dispatcher(
            agents={AgentType.RISK_ANALYSIS: object()},
            runner=runner,
            clock=lambda: 0.0,
            retry_interval_seconds=0.0,
        )

        outcomes = await dispatcher.dispatch(TaskPlan(tasks=[_risk_task()]), AgentExecutionContext())

        assert outcomes[0].status is TaskStatus.FAILED
        assert outcomes[0].error is not None
        assert outcomes[0].error.code == "subtask_failed"
        assert runner.calls == 1

    async def test_unregistered_agent_fails_without_running(self) -> None:
        """
        未注册 Agent 直接失败，不进执行器
        """
        runner = _FakeRunner([])
        dispatcher = Dispatcher(agents={}, runner=runner, clock=lambda: 0.0)

        outcomes = await dispatcher.dispatch(TaskPlan(tasks=[_risk_task()]), AgentExecutionContext())

        assert outcomes[0].status is TaskStatus.FAILED
        assert outcomes[0].error is not None
        assert outcomes[0].error.code == "agent_not_registered"
        assert runner.calls == 0

    async def test_passes_min_of_task_timeout_and_budget(self) -> None:
        """
        超时取单任务上限与剩余预算的较小值
        """
        runner = _FakeRunner([_success(AgentType.RISK_ANALYSIS)])
        dispatcher = Dispatcher(
            agents={AgentType.RISK_ANALYSIS: object()},
            runner=runner,
            clock=lambda: 0.0,
            task_timeout_seconds=50.0,
            total_timeout_seconds=55.0,
        )

        await dispatcher.dispatch(TaskPlan(tasks=[_risk_task()]), AgentExecutionContext())

        assert runner.timeouts == [50.0]

    async def test_budget_exhausted_before_run_skips_execution(self) -> None:
        """
        总预算已耗尽时不再以 0 秒超时执行，也不产生重试
        """
        runner = _FakeRunner([])
        dispatcher = Dispatcher(
            agents={AgentType.RISK_ANALYSIS: object()},
            runner=runner,
            clock=_SequenceClock([0.0, 60.0]),
            total_timeout_seconds=55.0,
        )

        outcomes = await dispatcher.dispatch(TaskPlan(tasks=[_risk_task()]), AgentExecutionContext())

        assert outcomes[0].status is TaskStatus.FAILED
        assert outcomes[0].error is not None
        assert outcomes[0].error.code == "subtask_timeout"
        assert outcomes[0].error.retryable is False
        assert outcomes[0].retry_count == 0
        assert runner.calls == 0

    async def test_budget_exhausted_after_timeout_does_not_retry(self) -> None:
        """
        超时后剩余预算不足时不重试，重试次数与可重试标记均为 0/False
        """
        runner = _FakeRunner([TimeoutError("slow")])
        dispatcher = Dispatcher(
            agents={AgentType.RISK_ANALYSIS: object()},
            runner=runner,
            clock=_SequenceClock([0.0, 0.0, 60.0]),
            task_timeout_seconds=50.0,
            total_timeout_seconds=55.0,
            retry_interval_seconds=0.0,
        )

        outcomes = await dispatcher.dispatch(TaskPlan(tasks=[_risk_task()]), AgentExecutionContext())

        assert outcomes[0].status is TaskStatus.FAILED
        assert outcomes[0].error is not None
        assert outcomes[0].error.code == "subtask_timeout"
        assert outcomes[0].error.retryable is False
        assert outcomes[0].retry_count == 0
        assert runner.calls == 1
