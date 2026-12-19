"""
测试步骤模型

@Author ByDWL
"""

from pydantic import Field

from app.models.base import CamelModel


class TestStep(CamelModel):
    """
    测试步骤
    """

    """
    动作
    """
    action: str = Field(..., description="动作")

    """
    目标
    """
    target: str = Field(..., description="目标")

    """
    输入值
    """
    value: str = Field(default="", description="输入值")
