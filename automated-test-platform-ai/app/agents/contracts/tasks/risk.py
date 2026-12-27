"""
风险评估子任务入参

@Author ByDWL
"""

from typing import Literal

from pydantic import Field

from app.models.common.base import CamelModel


class RiskTaskInput(CamelModel):
    """
    风险评估子任务入参
    """

    """判别字段
    """
    agent_type: Literal["risk_analysis"] = Field(default="risk_analysis", description="Agent类型")

    """变更文件路径列表
    """
    changed_files: list[str] = Field(default_factory=list, description="变更文件路径列表")

    """变更描述
    """
    change_description: str = Field(default="", description="变更描述")
