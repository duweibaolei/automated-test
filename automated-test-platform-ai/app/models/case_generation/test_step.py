"""
测试步骤模型

@Author ByDWL
"""

from pydantic import Field, field_validator

from app.models.common.base import CamelModel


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

    @field_validator("value", mode="before")
    @classmethod
    def normalize_value(cls, value: object) -> str:
        """
        将模型返回的 null 输入值归一化为空字符串

        参数：
            value: 原始输入值

        返回：
            str: 归一化后的输入值
        """
        return "" if value is None else str(value)
