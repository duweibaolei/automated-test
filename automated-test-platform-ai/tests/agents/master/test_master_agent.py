"""
总 Agent 测试
<p>
用假意图识别、假存储与假子 Agent 验证串流程、runId 归属、失败终态与异步幂等。
</p>

@Author ByDWL
"""

import asyncio

from app.agents.contracts.context import AgentContext, AgentExecutionContext, ContextUpdate
from app.agents.contracts.enums.agent_type import AgentType
from app.agents.contracts.enums.run_status import RunStatus
from app.agents.contracts.enums.task_status import TaskStatus
from app.agents.contracts.input.intent import IntentDetectionResult
from app.agents.contracts.input.request import AgentRunRequest
from app.agents.contracts.output.outcome import SubTaskOutcome
from app.agents.contracts.output.plan import SubTask
from app.agents.contracts.output.result import AgentRunResult
from app.agents.contracts.tasks.risk import RiskTaskInput
from app.agents.master.agent import MasterAgent
from app.agents.memory.in_memory_context_store import InMemoryContextStore
from app.agents.routing.rule_intent_resolver import RuleIntentResolver
from app.models.enums.analysis.risk_level import RiskLevel
from app.models.risk.result import RiskAssessmentResult


class _FixedResolver:
    """
    固定意图识别
    """

    def __init__(self, intents: list[AgentType]) -> None:
        self._intents = intents

    async def resolve(self, request: AgentRunRequest, context: AgentContext) -> IntentDetectionResult:
        return IntentDetectionResult(intents=self._intents, explicit=bool(self._intents), reason="test")


class _FakeContextStore:
    """
    假上下文存储
    """

    def __init__(self) -> None:
        self.saved: list[ContextUpdate] = []

    async def load(self, session_id: str) -> AgentContext:
        return AgentContext(session_id=session_id)

    async def save(self, update: ContextUpdate) -> None:
        self.saved.append(update)


class _FakeRunStore:
    """
    假运行态存储
    """

    def __init__(self, create_result: bool = True, existing: AgentRunResult | None = None) -> None:
        self._create_result = create_result
        self._existing = existing
        self.created: list[str] = []
        self.completed: list[AgentRunResult] = []

    async def create_if_absent(self, run_id: str) -> bool:
        self.created.append(run_id)
        return self._create_result

    async def complete(self, result: AgentRunResult) -> None:
        self.completed.append(result)

    async def get(self, run_id: str) -> AgentRunResult | None:
        return self._existing


class _SuccessAgent:
    """
    成功子 Agent
    """

    allowed_tools: tuple[str, ...] = ()

    def __init__(self, agent_type: AgentType) -> None:
        self.name = agent_type
        self.required_inputs: frozenset[str] = frozenset()
        self.calls = 0
        self.tasks: list[SubTask] = []

    async def execute(self, task: SubTask, ctx: AgentExecutionContext) -> SubTaskOutcome:
        self.calls += 1
        self.tasks.append(task)
        return SubTaskOutcome(
            task_id=task.task_id,
            agent_type=self.name,
            status=TaskStatus.SUCCESS,
            result=RiskAssessmentResult(
                risk_level=RiskLevel.LOW,
                risk_factors=[],
                recommendation="执行回归",
                affected_areas=[],
            ),
        )


class _FailingAgent:
    """
    失败子 Agent
    """

    allowed_tools: tuple[str, ...] = ()

    def __init__(self, agent_type: AgentType) -> None:
        self.name = agent_type
        self.required_inputs: frozenset[str] = frozenset()

    async def execute(self, task: SubTask, ctx: AgentExecutionContext) -> SubTaskOutcome:
        raise ValueError("boom")


def _master(
    intents: list[AgentType],
    agents: dict[AgentType, object],
    context_store: _FakeContextStore,
    run_store: _FakeRunStore,
) -> MasterAgent:
    """
    构造总 Agent

    参数：
        intents: 固定意图
        agents: 子 Agent 映射
        context_store: 上下文存储
        run_store: 运行态存储

    返回：
        MasterAgent: 总 Agent
    """
    return MasterAgent(
        intent_resolver=_FixedResolver(intents),
        agents=agents,  # type: ignore[arg-type]
        context_store=context_store,
        run_store=run_store,
        clock=lambda: 0.0,
        retry_interval_seconds=0.0,
    )


class TestMasterAgent:
    """
    总 Agent 测试
    """

    async def test_run_success_generates_run_id_and_persists(self) -> None:
        """
        成功后生成 runId 并回写上下文与运行记录
        """
        context_store = _FakeContextStore()
        run_store = _FakeRunStore()
        agent = _SuccessAgent(AgentType.RISK_ANALYSIS)
        master = _master([AgentType.RISK_ANALYSIS], {AgentType.RISK_ANALYSIS: agent}, context_store, run_store)

        result = await master.run(
            AgentRunRequest(session_id="s1", text="看看风险", changed_files=["a.java"])
        )

        assert result.status is RunStatus.SUCCESS
        assert result.run_id.startswith("run_")
        assert len(result.run_id) == 36
        assert context_store.saved[0].user_text == "看看风险"
        assert context_store.saved[0].resolved_inputs == {"changedFiles": ["a.java"]}
        assert context_store.saved[0].resolved_intents == [AgentType.RISK_ANALYSIS]
        assert run_store.completed[0].run_id == result.run_id
        assert agent.calls == 1

    async def test_run_without_intent_fails_with_terminal_state(self) -> None:
        """
        未识别意图时以 FAILED 终态返回可读提示，不抛异常
        """
        context_store = _FakeContextStore()
        run_store = _FakeRunStore()
        master = _master([], {}, context_store, run_store)

        result = await master.run(AgentRunRequest(session_id="s1"))

        assert result.status is RunStatus.FAILED
        assert [error.code for error in result.errors] == ["no_intent"]
        assert "无法识别意图" in result.summary
        assert "无法识别意图" in result.errors[0].message
        assert run_store.completed[0].status is RunStatus.FAILED

    async def test_run_respects_supplied_run_id(self) -> None:
        """
        调用方提供 runId 时直接沿用
        """
        context_store = _FakeContextStore()
        run_store = _FakeRunStore()
        agent = _SuccessAgent(AgentType.RISK_ANALYSIS)
        master = _master([AgentType.RISK_ANALYSIS], {AgentType.RISK_ANALYSIS: agent}, context_store, run_store)

        result = await master.run(
            AgentRunRequest(run_id="run_custom", session_id="s1", changed_files=["a.java"])
        )

        assert result.run_id == "run_custom"

    async def test_partial_when_one_agent_fails(self) -> None:
        """
        一个子任务失败时为 PARTIAL
        """
        context_store = _FakeContextStore()
        run_store = _FakeRunStore()
        master = _master(
            [AgentType.RISK_ANALYSIS, AgentType.SUMMARY],
            {
                AgentType.RISK_ANALYSIS: _SuccessAgent(AgentType.RISK_ANALYSIS),
                AgentType.SUMMARY: _FailingAgent(AgentType.SUMMARY),
            },
            context_store,
            run_store,
        )

        result = await master.run(AgentRunRequest(session_id="s1", changed_files=["a.java"]))

        assert result.status is RunStatus.PARTIAL
        assert len(result.errors) == 1

    async def test_submit_returns_existing_without_rerun(self) -> None:
        """
        相同 runId 已存在时直接返回，不重复编排
        """
        context_store = _FakeContextStore()
        existing = AgentRunResult(run_id="run_x", status=RunStatus.SUCCESS, summary="done")
        run_store = _FakeRunStore(create_result=False, existing=existing)
        agent = _SuccessAgent(AgentType.RISK_ANALYSIS)
        master = _master([AgentType.RISK_ANALYSIS], {AgentType.RISK_ANALYSIS: agent}, context_store, run_store)

        accepted = await master.submit(
            AgentRunRequest(run_id="run_x", session_id="s1", changed_files=["a.java"])
        )

        assert accepted.run_id == "run_x"
        assert accepted.status is RunStatus.SUCCESS
        assert agent.calls == 0
        assert run_store.completed == []

    async def test_submit_runs_in_background(self) -> None:
        """
        新建 runId 时后台执行并写入终态
        """
        context_store = _FakeContextStore()
        run_store = _FakeRunStore()
        agent = _SuccessAgent(AgentType.RISK_ANALYSIS)
        master = _master([AgentType.RISK_ANALYSIS], {AgentType.RISK_ANALYSIS: agent}, context_store, run_store)

        accepted = await master.submit(
            AgentRunRequest(run_id="run_async", session_id="s1", changed_files=["a.java"])
        )

        assert accepted.status is RunStatus.RUNNING
        for _ in range(100):
            if run_store.completed:
                break
            await asyncio.sleep(0)
        assert run_store.completed[0].status is RunStatus.SUCCESS

    async def test_multi_turn_reference_reuses_intent_and_inputs(self) -> None:
        """
        第二轮指代追问沿用上次意图与入参
        """
        context_store = InMemoryContextStore(clock=lambda: 0.0)
        run_store = _FakeRunStore()
        agent = _SuccessAgent(AgentType.RISK_ANALYSIS)
        master = MasterAgent(
            intent_resolver=RuleIntentResolver(),
            agents={AgentType.RISK_ANALYSIS: agent},  # type: ignore[arg-type]
            context_store=context_store,
            run_store=run_store,
            clock=lambda: 0.0,
            retry_interval_seconds=0.0,
        )

        first = await master.run(
            AgentRunRequest(session_id="s1", text="分析风险", changed_files=["a.java"])
        )
        second = await master.run(AgentRunRequest(session_id="s1", text="这次呢"))

        assert first.status is RunStatus.SUCCESS
        assert second.status is RunStatus.SUCCESS
        assert agent.calls == 2
        follow_up = agent.tasks[1]
        assert follow_up.agent_type is AgentType.RISK_ANALYSIS
        assert isinstance(follow_up.inputs, RiskTaskInput)
        assert follow_up.inputs.changed_files == ["a.java"]
        assert follow_up.missing_inputs == []
