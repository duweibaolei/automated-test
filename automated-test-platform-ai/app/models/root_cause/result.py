"""
根因分析结果模型

@Author ByDWL
"""

from pydantic import Field

from app.models.common.sourced_result import SourcedResult


class RootCauseResult(SourcedResult):
    """
    根因分析结果
    """

    """
    用例名称
    """
    case_name: str = Field(..., description="用例名称")

    """
    可能根因
    """
    root_cause: str = Field(..., description="可能根因")

    """
    置信度(0-1)
    """
    confidence: float = Field(..., ge=0.0, le=1.0, description="置信度(0-1)")

    """
    修复建议列表
    """
    suggestions: list[str] = Field(..., description="修复建议列表")

    """
    原始错误信息
    """
    error_message: str = Field(..., description="原始错误信息")
