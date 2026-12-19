"""
风险评估服务协议
定义风险评估的两条实现路径，编排层只依赖协议，不依赖具体实现。

@Author ByDWL
"""

from typing import Protocol

from app.models.knowledge.context import KnowledgeContextItem
from app.models.memory.context import MemoryContextItem
from app.models.risk.result import RiskAssessmentResult


class RiskLLMAnalyzerPort(Protocol):
    """
    LLM 风险评估协议
    """

    async def analyze(
        self,
        changed_files: list[str],
        change_description: str,
        knowledge_context: list[KnowledgeContextItem] | None = None,
        memory_context: list[MemoryContextItem] | None = None,
    ) -> RiskAssessmentResult | None:
        """
        使用 LLM 评估风险

        参数：
            changed_files: 变更文件路径列表
            change_description: 变更描述
            knowledge_context: 知识库检索上下文
            memory_context: 历史记忆上下文

        返回：
            RiskAssessmentResult | None: LLM 结果，失败返回 None
        """
        ...


class RiskRuleAnalyzerPort(Protocol):
    """
    规则风险评估协议
    """

    def analyze(
        self,
        changed_files: list[str],
        change_description: str,
    ) -> RiskAssessmentResult:
        """
        使用确定性规则评估风险

        参数：
            changed_files: 变更文件路径列表
            change_description: 变更描述

        返回：
            RiskAssessmentResult: 风险评估结果
        """
        ...
