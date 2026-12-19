"""
变更摘要能力端口

@Author ByDWL
"""

from typing import Protocol

from app.models.summary.result import ChangeSummaryResult


class SummaryCapabilityPort(Protocol):
    """
    变更摘要能力协议
    """

    async def generate(self, changed_files: list[str], diff_content: str = "") -> ChangeSummaryResult:
        """
        生成摘要

        参数：
            changed_files: 变更文件
            diff_content: 差异内容

        返回：
            ChangeSummaryResult: 摘要结果
        """
        ...
