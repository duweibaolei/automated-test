"""
工具执行器测试
<p>
时钟注入固定序列，耗时断言不依赖墙钟。
</p>

@Author ByDWL
"""

from collections.abc import Mapping
from typing import Any

import pytest

from app.agents.contracts.enums.agent_type import AgentType
from app.agents.contracts.enums.tool_call_status import ToolCallStatus
from app.agents.tools.decorator import collect_tools, register_tool
from app.agents.tools.executor import ToolExecutor
from app.agents.tools.registry import ToolNotAllowedError, ToolRegistry


class _SequenceClock:
    """
    固定序列时钟
    """

    def __init__(self, values: list[float]) -> None:
        self._values = values

    def __call__(self) -> float:
        return self._values.pop(0)


@register_tool(
    name="ok_tool",
    scopes=frozenset({AgentType.RISK_ANALYSIS}),
    description="成功工具",
)
async def _ok_tool(payload: Mapping[str, Any]) -> Mapping[str, Any]:
    """
    成功工具

    参数：
        payload: 入参

    返回：
        Mapping[str, Any]: 输出
    """
    return {"echo": payload["value"]}


@register_tool(
    name="fail_tool",
    scopes=frozenset({AgentType.RISK_ANALYSIS}),
    description="失败工具",
)
async def _fail_tool(payload: Mapping[str, Any]) -> Mapping[str, Any]:
    """
    失败工具

    参数：
        payload: 入参

    异常：
        ValueError: 固定失败
    """
    raise ValueError("boom")


@register_tool(
    name="timeout_tool",
    scopes=frozenset({AgentType.RISK_ANALYSIS}),
    description="超时工具",
)
async def _timeout_tool(payload: Mapping[str, Any]) -> Mapping[str, Any]:
    """
    超时工具

    参数：
        payload: 入参

    异常：
        TimeoutError: 固定超时
    """
    raise TimeoutError


class TestToolExecutor:
    """
    工具执行器测试
    """

    def _box(self) -> Any:
        """
        构造风险 Agent 工具箱

        返回：
            Any: 工具箱
        """
        registry = ToolRegistry(collect_tools(_ok_tool, _fail_tool, _timeout_tool))
        return registry.resolve(AgentType.RISK_ANALYSIS)

    async def test_success_records_hashes_and_latency(self) -> None:
        """
        成功调用应记录哈希与耗时
        """
        executor = ToolExecutor(run_id="run_x", session_id="s1", clock=_SequenceClock([1.0, 1.25]))

        result = await executor.execute(
            agent_type=AgentType.RISK_ANALYSIS,
            box=self._box(),
            tool_name="ok_tool",
            payload={"value": 1},
        )

        assert result.value == {"echo": 1}
        assert result.record.status is ToolCallStatus.SUCCESS
        assert result.record.latency_ms == 250
        assert len(result.record.input_hash) == 64
        assert len(result.record.output_hash) == 64
        assert result.record.run_id == "run_x"
        assert result.record.session_id == "s1"

    async def test_failure_is_recorded_not_raised(self) -> None:
        """
        工具失败只记录不抛出
        """
        executor = ToolExecutor(clock=_SequenceClock([0.0, 0.0]))

        result = await executor.execute(
            agent_type=AgentType.RISK_ANALYSIS,
            box=self._box(),
            tool_name="fail_tool",
            payload={},
        )

        assert result.value is None
        assert result.record.status is ToolCallStatus.FAILED
        assert result.record.error_message == "boom"

    async def test_timeout_is_recorded(self) -> None:
        """
        超时应记录为 timeout
        """
        executor = ToolExecutor(clock=_SequenceClock([0.0, 0.0]))

        result = await executor.execute(
            agent_type=AgentType.RISK_ANALYSIS,
            box=self._box(),
            tool_name="timeout_tool",
            payload={},
        )

        assert result.record.status is ToolCallStatus.TIMEOUT

    async def test_unauthorized_tool_raises(self) -> None:
        """
        非本 Agent 的工具应抛错
        """
        registry = ToolRegistry(collect_tools(_ok_tool))
        executor = ToolExecutor(clock=_SequenceClock([0.0]))

        with pytest.raises(ToolNotAllowedError):
            await executor.execute(
                agent_type=AgentType.SUMMARY,
                box=registry.resolve(AgentType.SUMMARY),
                tool_name="ok_tool",
                payload={},
            )
