"""
运行态存储测试
<p>
验证 runId 幂等、终态读回与 TTL 过期。
</p>

@Author ByDWL
"""

from app.agents.contracts.enums.run_status import RunStatus
from app.agents.contracts.output.result import AgentRunResult
from app.agents.runstore.in_memory_run_store import InMemoryRunStore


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


class TestInMemoryRunStore:
    """
    运行态存储测试
    """

    async def test_create_is_idempotent(self) -> None:
        """
        同一 runId 只创建一次
        """
        store = InMemoryRunStore(clock=_ManualClock())

        assert await store.create_if_absent("run_1") is True
        assert await store.create_if_absent("run_1") is False

    async def test_complete_and_read_back(self) -> None:
        """
        终态结果可读回且相互隔离
        """
        store = InMemoryRunStore(clock=_ManualClock())
        await store.create_if_absent("run_1")

        await store.complete(AgentRunResult(run_id="run_1", status=RunStatus.SUCCESS, summary="ok"))
        result = await store.get("run_1")

        assert result is not None
        assert result.status is RunStatus.SUCCESS
        result.summary = "mutated"
        assert (await store.get("run_1")).summary == "ok"

    async def test_expires_after_ttl(self) -> None:
        """
        超过 TTL 后记录失效并允许重建
        """
        clock = _ManualClock()
        store = InMemoryRunStore(ttl_seconds=10, clock=clock)
        await store.create_if_absent("run_1")

        clock.advance(10)

        assert await store.get("run_1") is None
        assert await store.create_if_absent("run_1") is True
