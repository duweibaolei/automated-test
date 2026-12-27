"""
生成的测试用例模型

@Author ByDWL
"""

from pydantic import Field

from app.models.case_generation.test_step import TestStep
from app.models.common.base import CamelModel


class GeneratedTestCase(CamelModel):
    """
    生成的测试用例
    """

    """
    用例名称
    """
    name: str = Field(..., description="用例名称")

    """
    测试步骤
    """
    steps: list[TestStep] = Field(..., description="测试步骤")

    """
    断言列表
    """
    assertions: list[str] = Field(..., description="断言列表")
