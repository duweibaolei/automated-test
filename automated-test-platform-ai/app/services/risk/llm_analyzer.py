"""
LLM 风险评估分析器
只负责 LLM 路径：组装提示词、调用客户端、提取 JSON、校验模型。

@Author ByDWL
"""

from app.clients.llm import LLMClient
from app.models.enums.analysis.result_source import ResultSource
from app.models.knowledge.context import KnowledgeContextItem
from app.models.memory.context import MemoryContextItem
from app.models.risk.result import RiskAssessmentResult
from app.prompts.analysis.risk_assessment import (
    RISK_ASSESSMENT_SYSTEM_PROMPT,
    RISK_ASSESSMENT_USER_PROMPT,
)
from app.prompts.context.knowledge_context import format_knowledge_context
from app.prompts.context.memory_context import format_memory_context
from app.services.llm.pipeline import analyze_json


class RiskLLMAnalyzer:
    """
    LLM 风险评估分析器
    """

    def __init__(self, client: LLMClient) -> None:
        """
        初始化分析器

        参数：
            client: LLM HTTP 客户端
        """
        self._client = client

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
        prompt = RISK_ASSESSMENT_USER_PROMPT.format(
            changed_files="\n".join(f"- {path}" for path in changed_files),
            change_description=change_description or "(无)",
            knowledge_context=format_knowledge_context(knowledge_context),
            memory_context=format_memory_context(memory_context),
        )
        return await analyze_json(
            self._client,
            system_prompt=RISK_ASSESSMENT_SYSTEM_PROMPT,
            user_prompt=prompt,
            result_model=RiskAssessmentResult,
            extra_fields={"source": ResultSource.LLM.value},
            label="风险评估",
        )
