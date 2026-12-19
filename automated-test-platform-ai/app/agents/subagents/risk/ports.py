"""
风险评估能力端口

@Author ByDWL
"""

from typing import Protocol

from app.models.risk.result import RiskAssessmentResult


class RiskCapabilityPort(Protocol):
    """
    风险评估能力协议
    只声明子 Agent 需要的方法，复用现有 RiskService.assess。
    """

    async def assess(self, changed_files: list[str], change_description: str = "") -> RiskAssessmentResult:
        """
        评估风险

        参数：
            changed_files: 变更文件
            change_description: 变更描述

        返回：
            RiskAssessmentResult: 风险结果
        """
        ...
