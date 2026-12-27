"""
风险因素模型

@Author ByDWL
"""

from pydantic import Field

from app.models.common.base import CamelModel


class RiskFactor(CamelModel):
    """
    风险因素
    """

    """
    因素名称
    """
    factor: str = Field(..., description="因素名称")

    """
    因素取值
    """
    value: str = Field(..., description="因素取值")
