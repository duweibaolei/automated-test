"""
git diff 内建工具测试
<p>
通过替换 Java 客户端函数验证截断、透传与注册结果，不发起真实网络请求。
</p>

@Author ByDWL
"""

import importlib

import pytest

from app.agents.contracts.enums.agent_type import AgentType
from app.agents.tools.builtin import BUILTIN_TOOLS
from app.agents.tools.builtin.git_diff import git_diff
from app.models.code_analysis.change_analysis_diff import ChangeAnalysisDiff

"""
git_diff 工具模块本身；包级同名函数会遮蔽子模块属性，这里显式取模块用于打桩
"""
git_diff_module = importlib.import_module("app.agents.tools.builtin.git_diff")


async def _fake_diff(_: int) -> ChangeAnalysisDiff:
    """
    模拟 Java 差异响应

    参数：
        _: 分析 ID（未使用）

    返回：
        ChangeAnalysisDiff: 差异响应
    """
    return ChangeAnalysisDiff(diff="a" * 500, truncated=False)


async def test_git_diff_is_registered_for_all_agents() -> None:
    """
    工具已注册且覆盖四个 Agent 类型
    """
    descriptor = next(item for item in BUILTIN_TOOLS if item.name == "git_diff")

    assert descriptor.scopes == frozenset(AgentType)
    assert descriptor.input_model is not None
    assert descriptor.output_model is not None


async def test_git_diff_truncates_to_budget(monkeypatch: pytest.MonkeyPatch) -> None:
    """
    超过字符上限时截断并标记
    """
    monkeypatch.setattr(git_diff_module, "fetch_change_analysis_diff", _fake_diff)

    result = await git_diff({"analysis_id": 7, "max_chars": 200})

    assert len(result["diff"]) == 200
    assert result["truncated"] is True
    assert result["original_length"] == 500


async def test_git_diff_keeps_java_truncated_flag(monkeypatch: pytest.MonkeyPatch) -> None:
    """
    Java 已标记截断时结果同样标记
    """

    async def _short_diff(_: int) -> ChangeAnalysisDiff:
        return ChangeAnalysisDiff(diff="diff --git a/a b/a", truncated=True)

    monkeypatch.setattr(git_diff_module, "fetch_change_analysis_diff", _short_diff)

    result = await git_diff({"analysis_id": 8})

    assert result["diff"] == "diff --git a/a b/a"
    assert result["truncated"] is True
    assert result["original_length"] == len("diff --git a/a b/a")
