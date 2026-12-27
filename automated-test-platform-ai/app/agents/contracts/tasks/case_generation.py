"""
用例生成子任务入参

@Author ByDWL
"""

from typing import Literal

from pydantic import Field

from app.models.common.base import CamelModel


class CaseGenerationTaskInput(CamelModel):
    """
    用例生成子任务入参
    """

    """判别字段
    """
    agent_type: Literal["case_generation"] = Field(default="case_generation", description="Agent类型")

    """页面 URL
    """
    page_url: str = Field(default="", description="页面URL")

    """页面描述
    """
    page_description: str = Field(default="", description="页面描述")

    """测试需求描述
    """
    requirement: str = Field(default="", description="测试需求描述")
