"""
用例生成结果模型

@Author ByDWL
"""

from pydantic import Field

from app.models.case_generation.test_case import GeneratedTestCase
from app.models.common.sourced_result import SourcedResult


class CaseGenerationResult(SourcedResult):
    """
    用例生成结果
    """

    """
    页面URL
    """
    page_url: str = Field(..., description="页面URL")

    """
    生成的用例列表
    """
    test_cases: list[GeneratedTestCase] = Field(..., description="生成的用例列表")
