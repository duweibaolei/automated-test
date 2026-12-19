"""
风险等级枚举

@Author ByDWL
"""

from enum import Enum


class RiskLevel(str, Enum):
    """
    风险等级
    """

    """
    高风险
    """
    HIGH = "high"

    """
    中风险
    """
    MEDIUM = "medium"

    """
    低风险
    """
    LOW = "low"
