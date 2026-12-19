"""
变更摘要服务协议
定义摘要生成的两条实现路径，编排层只依赖协议。

@Author ByDWL
"""

from typing import Protocol

from app.models.knowledge.context import KnowledgeContextItem
from app.models.memory.context import MemoryContextItem
from app.models.summary.result import ChangeSummaryResult


class SummaryLLMAnalyzerPort(Protocol):
    """
    LLM 变更摘要协议
    """

    async def generate(
        self,
        changed_files: list[str],
        diff_content: str,
        knowledge_context: list[KnowledgeContextItem] | None = None,
        memory_context: list[MemoryContextItem] | None = None,
    ) -> ChangeSummaryResult | None:
        """
        使用 LLM 生成摘要

        参数：
            changed_files: 变更文件路径列表
            diff_content: 变更差异内容
            knowledge_context: 知识库检索上下文
            memory_context: 历史记忆上下文

        返回：
            ChangeSummaryResult | None: LLM 结果，失败返回 None
        """
        ...


class SummaryRuleAnalyzerPort(Protocol):
    """
    规则变更摘要协议
    """

    def generate(self, changed_files: list[str]) -> ChangeSummaryResult:
        """
        使用确定性规则生成摘要

        参数：
            changed_files: 变更文件路径列表

        返回：
            ChangeSummaryResult: 变更摘要结果
        """
        ...
