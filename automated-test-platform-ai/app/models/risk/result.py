"""
风险评估结果模型

@Author ByDWL
"""

from pydantic import Field

from app.models.common.sourced_result import SourcedResult
from app.models.enums.analysis.risk_level import RiskLevel
from app.models.risk.risk_factor import RiskFactor


class RiskAssessmentResult(SourcedResult):
    """
    风险评估结果
    """

    """
    风险等级
    """
    risk_level: RiskLevel = Field(..., description="风险等级")

    """
    风险因素列表
    """
    risk_factors: list[RiskFactor] = Field(..., description="风险因素列表")

    """
    测试建议
    """
    recommendation: str = Field(..., description="测试建议")

    """
    可能受影响的功能区域
    """
    affected_areas: list[str] = Field(..., description="可能受影响的功能区域")
