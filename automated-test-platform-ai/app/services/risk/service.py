"""
风险评估编排服务
只负责编排：优先 LLM，失败或不可用时回落规则；不写 Prompt、HTTP 或规则细节。

@Author ByDWL
"""

from app.models.knowledge.context import KnowledgeContextItem
from app.models.memory.context import MemoryContextItem
from app.models.risk.result import RiskAssessmentResult
from app.services.llm_fallback import LLMFallbackExecutor
from app.services.risk.ports import RiskLLMAnalyzerPort, RiskRuleAnalyzerPort


class RiskService:
    """
    风险评估服务
    """

    def __init__(
        self,
        llm_analyzer: RiskLLMAnalyzerPort,
        rule_analyzer: RiskRuleAnalyzerPort,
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

    async def assess(
        self,
        changed_files: list[str],
        change_description: str = "",
        knowledge_context: list[KnowledgeContextItem] | None = None,
        memory_context: list[MemoryContextItem] | None = None,
    ) -> RiskAssessmentResult:
        """
        评估代码变更风险

        参数：
            changed_files: 变更文件路径列表
            change_description: 变更描述
            knowledge_context: 知识库检索上下文，仅 LLM 路径使用
            memory_context: 历史记忆上下文，仅 LLM 路径使用

        返回：
            RiskAssessmentResult: 风险评估结果
        """
        return await self._fallback.execute(
            lambda: self._llm_analyzer.analyze(
                changed_files, change_description, knowledge_context, memory_context
            ),
            lambda: self._rule_analyzer.analyze(changed_files, change_description),
            "risk-assessment",
        )
