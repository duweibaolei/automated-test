"""
工具注册表测试

@Author ByDWL
"""

import pytest

from app.agents.contracts.enums.agent_type import AgentType
from app.agents.tools.decorator import collect_tools, register_tool
from app.agents.tools.registry import ToolNotAllowedError, ToolRegistry


@register_tool(
    name="git_diff",
    scopes=frozenset({AgentType.RISK_ANALYSIS}),
    description="读取变更 diff",
)
async def _git_diff(payload: dict[str, object]) -> dict[str, object]:
    """
    测试工具

    参数：
        payload: 入参

    返回：
        dict[str, object]: 输出
    """
    return {"ok": True, "payload": payload}


class TestToolRegistry:
    """
    工具注册表测试
    """

    def test_collect_and_resolve_by_scope(self) -> None:
        """
        注册后按 Agent 范围解析
        """
        registry = ToolRegistry(collect_tools(_git_diff))

        risk_box = registry.resolve(AgentType.RISK_ANALYSIS)
        summary_box = registry.resolve(AgentType.SUMMARY)

        assert risk_box.names() == ("git_diff",)
        assert "git_diff" in risk_box
        assert summary_box.names() == ()

    def test_unauthorized_tool_raises(self) -> None:
        """
        未授权工具应抛错
        """
        registry = ToolRegistry(collect_tools(_git_diff))

        with pytest.raises(ToolNotAllowedError):
            registry.resolve(AgentType.SUMMARY).get("git_diff")

    def test_all_returns_registered_descriptors(self) -> None:
        """
        all() 返回全部工具
        """
        registry = ToolRegistry(collect_tools(_git_diff))

        assert [descriptor.name for descriptor in registry.all()] == ["git_diff"]
