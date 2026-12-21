"""
git diff 内建工具
首个真实内建工具：按分析 ID 读取 Java 已落库的脱敏补丁，按字符上限截断后返回。
读取走只读接口，工具本身不写任何数据。

@Author ByDWL
"""

from collections.abc import Mapping
from typing import Any

from pydantic import BaseModel, Field

from app.agents.contracts.enums.agent_type import AgentType
from app.agents.tools.decorator import register_tool
from app.clients.java_api_client import fetch_change_analysis_diff
from app.core.constants.tools import (
    GIT_DIFF_DEFAULT_MAX_CHARS,
    GIT_DIFF_MAX_MAX_CHARS,
    GIT_DIFF_MIN_MAX_CHARS,
    GIT_DIFF_TOOL_TIMEOUT_SECONDS,
)


class GitDiffInput(BaseModel):
    """
    git diff 入参
    """

    """变更分析 ID
    """
    analysis_id: int = Field(gt=0, description="变更分析 ID")

    """补丁字符上限
    """
    max_chars: int = Field(
        default=GIT_DIFF_DEFAULT_MAX_CHARS,
        ge=GIT_DIFF_MIN_MAX_CHARS,
        le=GIT_DIFF_MAX_MAX_CHARS,
        description="返回补丁的最大字符数",
    )


class GitDiffOutput(BaseModel):
    """
    git diff 出参
    """

    """变更分析 ID
    """
    analysis_id: int

    """脱敏补丁
    """
    diff: str

    """是否因字符上限被截断
    """
    truncated: bool

    """原始补丁字符数
    """
    original_length: int


@register_tool(
    name="git_diff",
    scopes=frozenset(AgentType),
    description="读取某次变更分析已落库的脱敏 git 补丁，并按字符上限截断；仅只读，不访问远端仓库",
    input_model=GitDiffInput,
    output_model=GitDiffOutput,
    timeout_seconds=GIT_DIFF_TOOL_TIMEOUT_SECONDS,
)
async def git_diff(payload: Mapping[str, Any]) -> dict[str, Any]:
    """
    读取并截断变更分析补丁

    参数：
        payload: 工具入参

    返回：
        dict[str, Any]: 含 diff、truncated 与 original_length 的字典
    """
    params = GitDiffInput.model_validate(payload)
    analysis = await fetch_change_analysis_diff(params.analysis_id)
    diff = analysis.diff or ""
    truncated = bool(analysis.truncated) or len(diff) > params.max_chars
    return GitDiffOutput(
        analysis_id=params.analysis_id,
        diff=diff[: params.max_chars],
        truncated=truncated,
        original_length=len(diff),
    ).model_dump()
