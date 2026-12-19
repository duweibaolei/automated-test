"""
用例生成编排服务
只负责编排：优先 LLM，失败或不可用时回落规则。

@Author ByDWL
"""

from app.models.case_generation.result import CaseGenerationResult
from app.models.knowledge.context import KnowledgeContextItem
from app.models.memory.context import MemoryContextItem
from app.services.case_generation.ports import (
    CaseGenerationLLMAnalyzerPort,
    CaseGenerationRuleAnalyzerPort,
)
from app.services.llm_fallback import LLMFallbackExecutor


class CaseGenerationService:
    """
    用例生成服务
    """

    def __init__(
        self,
        llm_analyzer: CaseGenerationLLMAnalyzerPort,
        rule_analyzer: CaseGenerationRuleAnalyzerPort,
        fallback: LLMFallbackExecutor,
    ) -> None:
        """
        初始化服务

        参数：
            llm_analyzer: LLM 分析器
            rule_analyzer: 规则分析器
            fallback: LLM 回落执行器（由装配点注入）
        """
        self._llm_analyzer = llm_analyzer
        self._rule_analyzer = rule_analyzer
        self._fallback = fallback

    async def generate(
        self,
        page_url: str,
        page_description: str,
        requirement: str = "",
        knowledge_context: list[KnowledgeContextItem] | None = None,
        memory_context: list[MemoryContextItem] | None = None,
    ) -> CaseGenerationResult:
        """
        生成测试用例

        参数：
            page_url: 页面URL
            page_description: 页面描述
            requirement: 测试需求
            knowledge_context: 知识库检索上下文，仅 LLM 路径使用
            memory_context: 历史记忆上下文，仅 LLM 路径使用

        返回：
            CaseGenerationResult: 用例生成结果
        """
        return await self._fallback.execute(
            lambda: self._llm_analyzer.generate(
                page_url, page_description, requirement, knowledge_context, memory_context
            ),
            lambda: self._rule_analyzer.generate(page_url, page_description, requirement),
            "case-generation",
        )
