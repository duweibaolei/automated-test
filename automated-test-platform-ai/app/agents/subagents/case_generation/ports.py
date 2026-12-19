"""
用例生成能力端口

@Author ByDWL
"""

from typing import Protocol

from app.models.case_generation.result import CaseGenerationResult


class CaseGenerationCapabilityPort(Protocol):
    """
    用例生成能力协议
    """

    async def generate(
        self,
        page_url: str,
        page_description: str,
        requirement: str = "",
    ) -> CaseGenerationResult:
        """
        生成用例

        参数：
            page_url: 页面 URL
            page_description: 页面描述
            requirement: 测试需求

        返回：
            CaseGenerationResult: 用例生成结果
        """
        ...
