"""
根因分析子任务入参

@Author ByDWL
"""

from typing import Literal

from pydantic import Field

from app.models.common.base import CamelModel


class RootCauseTaskInput(CamelModel):
    """
    根因分析子任务入参
    """

    """判别字段
    """
    agent_type: Literal["root_cause"] = Field(default="root_cause", description="Agent类型")

    """用例名称
    """
    case_name: str = Field(default="", description="用例名称")

    """错误信息
    """
    error_message: str = Field(default="", description="错误信息")

    """执行日志
    """
    execution_log: str = Field(default="", description="执行日志")
