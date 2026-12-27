"""
LLM 用例生成分析器
只负责 LLM 路径：组装提示词、调用客户端、提取 JSON、校验模型。

@Author ByDWL
"""

from typing import Any

from app.clients.llm import LLMClient
from app.models.case_generation.result import CaseGenerationResult
from app.models.enums.analysis.result_source import ResultSource
from app.models.knowledge.context import KnowledgeContextItem
from app.models.memory.context import MemoryContextItem
from app.prompts.analysis.case_generation import (
    CASE_GENERATION_SYSTEM_PROMPT,
    CASE_GENERATION_USER_PROMPT,
)
from app.prompts.context.knowledge_context import format_knowledge_context
from app.prompts.context.memory_context import format_memory_context
from app.services.llm.pipeline import analyze_json


class CaseGenerationLLMAnalyzer:
    """
    LLM 用例生成分析器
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
        prompt = CASE_GENERATION_USER_PROMPT.format(
            page_url=page_url,
            page_description=page_description,
            requirement=requirement or "(无)",
            knowledge_context=format_knowledge_context(knowledge_context),
            memory_context=format_memory_context(memory_context),
        )
        return await analyze_json(
            self._client,
            system_prompt=CASE_GENERATION_SYSTEM_PROMPT,
            user_prompt=prompt,
            result_model=CaseGenerationResult,
            extra_fields={
                "page_url": page_url,
                "source": ResultSource.LLM.value,
            },
            label="用例生成",
            payload_normalizer=_normalize_generation_payload,
        )


def _normalize_generation_payload(payload: Any) -> dict[str, Any] | None:
    """
    兼容模型直接返回用例数组或单个用例对象的输出

    参数：
        payload: 提取到的 JSON 载荷

    返回：
        dict[str, Any] | None: 归一化后的载荷
    """
    if isinstance(payload, list):
        return {"test_cases": payload}
    if isinstance(payload, dict):
        if "test_cases" in payload or "testCases" in payload:
            return payload
        if "name" in payload and "steps" in payload:
            return {"test_cases": [payload]}
        return payload
    return None
