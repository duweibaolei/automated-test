"""
用例生成服务协议
定义用例生成的两条实现路径，编排层只依赖协议。

@Author ByDWL
"""

from typing import Protocol

from app.models.case_generation.result import CaseGenerationResult
from app.models.knowledge.context import KnowledgeContextItem
from app.models.memory.context import MemoryContextItem


class CaseGenerationLLMAnalyzerPort(Protocol):
    """
    LLM 用例生成协议
    """

    async def generate(
        self,
        page_url: str,
        page_description: str,
        requirement: str,
        knowledge_context: list[KnowledgeContextItem] | None = None,
        memory_context: list[MemoryContextItem] | None = None,
    ) -> CaseGenerationResult | None:
        """
        使用 LLM 生成用例

        参数：
            page_url: 页面URL
            page_description: 页面描述
            requirement: 测试需求
            knowledge_context: 知识库检索上下文
            memory_context: 历史记忆上下文

        返回：
            CaseGenerationResult | None: LLM 结果，失败返回 None
        """
        ...


class CaseGenerationRuleAnalyzerPort(Protocol):
    """
    规则用例生成协议
    """

    def generate(
        self,
        page_url: str,
        page_description: str,
        requirement: str,
    ) -> CaseGenerationResult:
        """
        使用确定性规则生成骨架用例

        参数：
            page_url: 页面URL
            page_description: 页面描述
            requirement: 测试需求

        返回：
            CaseGenerationResult: 用例生成结果
        """
        ...
