"""
Agent 类型枚举

@Author ByDWL
"""

from enum import Enum


class AgentType(str, Enum):
    """
    Agent 类型
    与现有四个能力一一对应，不新增能力。
    """

    """
    风险评估
    """
    RISK_ANALYSIS = "risk_analysis"

    """
    变更摘要
    """
    SUMMARY = "summary"

    """
    根因分析
    """
    ROOT_CAUSE = "root_cause"

    """
    用例生成
    """
    CASE_GENERATION = "case_generation"
