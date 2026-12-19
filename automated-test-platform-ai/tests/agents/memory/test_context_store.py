"""
短期上下文存储测试
<p>
用可推进的假时钟验证 TTL 与轮次裁剪，不做墙钟断言。
</p>

@Author ByDWL
"""

from app.agents.contracts.context import ContextUpdate
from app.agents.contracts.enums.agent_type import AgentType
from app.agents.memory.in_memory_context_store import InMemoryContextStore


class _ManualClock:
    """
    手动时钟
    """

    def __init__(self) -> None:
        self.now = 0.0

    def __call__(self) -> float:
        return self.now

    def advance(self, seconds: float) -> None:
        """
        推进时钟

        参数：
            seconds: 秒数
        """
        self.now += seconds


class TestInMemoryContextStore:
    """
    短期上下文存储测试
    """

    async def test_roundtrip_turns_and_inputs(self) -> None:
        """
        写回后可读取轮次与已解析入参
        """
        store = InMemoryContextStore(clock=_ManualClock())

        await store.save(
            ContextUpdate(
                session_id="s1",
                user_text="分析风险",
                agent_summary="已完成",
                resolved_inputs={"changedFiles": ["a.java"]},
            )
        )

        context = await store.load("s1")

        assert [turn.role for turn in context.turns] == ["user", "agent"]
        assert context.turns[1].agent_type == "master"
        assert context.last_inputs == {"changedFiles": ["a.java"]}

    async def test_trims_to_max_turns(self) -> None:
        """
        超出上限时只保留最近轮次
        """
        store = InMemoryContextStore(max_turns=2, clock=_ManualClock())

        await store.save(ContextUpdate(session_id="s1", user_text="u0", agent_summary="a0"))
        await store.save(ContextUpdate(session_id="s1", user_text="u1", agent_summary="a1"))

        context = await store.load("s1")

        assert [turn.content for turn in context.turns] == ["u1", "a1"]

    async def test_expires_after_ttl(self) -> None:
        """
        超过 TTL 后上下文失效
        """
        clock = _ManualClock()
        store = InMemoryContextStore(ttl_seconds=10, clock=clock)
        await store.save(ContextUpdate(session_id="s1", user_text="u0", agent_summary="a0"))

        clock.advance(5)
        assert len((await store.load("s1")).turns) == 2

        clock.advance(5)
        assert (await store.load("s1")).turns == []

    async def test_merges_resolved_inputs(self) -> None:
        """
        多次写回应合并已解析入参
        """
        store = InMemoryContextStore(clock=_ManualClock())

        await store.save(ContextUpdate(session_id="s1", resolved_inputs={"changedFiles": ["a.java"]}))
        await store.save(ContextUpdate(session_id="s1", resolved_inputs={"caseName": "case"}))

        context = await store.load("s1")

        assert context.last_inputs == {"changedFiles": ["a.java"], "caseName": "case"}

    async def test_empty_session_is_not_stored(self) -> None:
        """
        空 sessionId 不写入
        """
        store = InMemoryContextStore(clock=_ManualClock())

        await store.save(ContextUpdate(session_id="", user_text="u0"))

        assert (await store.load("")).turns == []

    async def test_replaces_and_keeps_last_intents(self) -> None:
        """
        上次意图取最近一次识别结果，空结果不覆盖
        """
        store = InMemoryContextStore(clock=_ManualClock())

        await store.save(
            ContextUpdate(
                session_id="s1",
                user_text="分析风险",
                resolved_intents=[AgentType.RISK_ANALYSIS],
            )
        )
        assert (await store.load("s1")).last_intents == [AgentType.RISK_ANALYSIS]

        await store.save(
            ContextUpdate(session_id="s1", user_text="生成摘要", resolved_intents=[AgentType.SUMMARY])
        )
        assert (await store.load("s1")).last_intents == [AgentType.SUMMARY]

        await store.save(ContextUpdate(session_id="s1", user_text="继续"))
        assert (await store.load("s1")).last_intents == [AgentType.SUMMARY]
