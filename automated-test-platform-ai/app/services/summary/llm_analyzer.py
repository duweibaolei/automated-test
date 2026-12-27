"""
LLM 变更摘要分析器
只负责 LLM 路径：组装提示词、调用客户端、提取 JSON、校验模型。

@Author ByDWL
"""

from app.clients.llm import LLMClient
from app.core.constants.prompts import LLM_INPUT_PREVIEW_MAX_CHARS
from app.models.enums.analysis.result_source import ResultSource
from app.models.knowledge.context import KnowledgeContextItem
from app.models.memory.context import MemoryContextItem
from app.models.summary.result import ChangeSummaryResult
from app.prompts.analysis.summary import SUMMARY_SYSTEM_PROMPT, SUMMARY_USER_PROMPT
from app.prompts.context.knowledge_context import format_knowledge_context
from app.prompts.context.memory_context import format_memory_context
from app.services.llm.pipeline import analyze_json


class SummaryLLMAnalyzer:
    """
    LLM 变更摘要分析器
    """

    def __init__(self, client: LLMClient) -> None:
        """
        初始化分析器

        参数：
            client: LLM HTTP 客户端
        """
        self._client = client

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
        prompt = SUMMARY_USER_PROMPT.format(
            changed_files="\n".join(f"- {path}" for path in changed_files),
            diff_content=diff_content[:LLM_INPUT_PREVIEW_MAX_CHARS] or "(无)",
            knowledge_context=format_knowledge_context(knowledge_context),
            memory_context=format_memory_context(memory_context),
        )
        return await analyze_json(
            self._client,
            system_prompt=SUMMARY_SYSTEM_PROMPT,
            user_prompt=prompt,
            result_model=ChangeSummaryResult,
            extra_fields={
                "changed_files": changed_files,
                "source": ResultSource.LLM.value,
            },
            label="变更摘要",
        )
