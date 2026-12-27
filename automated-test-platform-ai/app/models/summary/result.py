"""
变更摘要结果模型

@Author ByDWL
"""

from pydantic import Field

from app.models.common.sourced_result import SourcedResult


class ChangeSummaryResult(SourcedResult):
    """
    变更摘要结果
    """

    """
    变更摘要
    """
    summary: str = Field(..., description="变更摘要")

    """
    测试建议列表
    """
    test_suggestions: list[str] = Field(..., description="测试建议列表")

    """
    变更文件列表
    """
    changed_files: list[str] = Field(..., description="变更文件列表")
