"""
变更摘要子任务入参

@Author ByDWL
"""

from typing import Literal

from pydantic import Field

from app.models.common.base import CamelModel


class SummaryTaskInput(CamelModel):
    """
    变更摘要子任务入参
    """

    """判别字段
    """
    agent_type: Literal["summary"] = Field(default="summary", description="Agent类型")

    """变更文件路径列表
    """
    changed_files: list[str] = Field(default_factory=list, description="变更文件路径列表")

    """变更差异内容
    """
    diff_content: str = Field(default="", description="变更差异内容")
