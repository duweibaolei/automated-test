"""
变更摘要编排服务
只负责编排：优先 LLM，失败或不可用时回落规则。

@Author ByDWL
"""

from app.models.knowledge.context import KnowledgeContextItem
from app.models.memory.context import MemoryContextItem
from app.models.summary.result import ChangeSummaryResult
from app.services.llm_fallback import LLMFallbackExecutor
from app.services.summary.ports import SummaryLLMAnalyzerPort, SummaryRuleAnalyzerPort


class SummaryService:
    """
    变更摘要服务
    """

    def __init__(
        self,
        llm_analyzer: SummaryLLMAnalyzerPort,
        rule_analyzer: SummaryRuleAnalyzerPort,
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
        changed_files: list[str],
        diff_content: str = "",
        knowledge_context: list[KnowledgeContextItem] | None = None,
        memory_context: list[MemoryContextItem] | None = None,
    ) -> ChangeSummaryResult:
        """
        生成变更摘要

        参数：
            changed_files: 变更文件路径列表
            diff_content: 变更差异内容
            knowledge_context: 知识库检索上下文，仅 LLM 路径使用
            memory_context: 历史记忆上下文，仅 LLM 路径使用

        返回：
            ChangeSummaryResult: 变更摘要结果
        """
        return await self._fallback.execute(
            lambda: self._llm_analyzer.generate(changed_files, diff_content, knowledge_context, memory_context),
            lambda: self._rule_analyzer.generate(changed_files),
            "change-summary",
        )
