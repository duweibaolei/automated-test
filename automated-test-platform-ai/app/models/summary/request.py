"""
变更摘要请求模型

@Author ByDWL
"""

from typing import Annotated

from pydantic import Field

from app.core.constants.api.limits import (
    MAX_CHANGED_FILES,
    MAX_CONTEXT_ITEMS,
    MAX_DIFF_CHARS,
    MAX_PATH_CHARS,
)
from app.models.common.base import CamelModel
from app.models.knowledge.context import KnowledgeContextItem
from app.models.memory.context import MemoryContextItem


class SummaryRequest(CamelModel):
    """
    变更摘要请求
    """

    """
    变更文件路径列表
    """
    changed_files: list[Annotated[str, Field(max_length=MAX_PATH_CHARS)]] = Field(
        ...,
        min_length=1,
        max_length=MAX_CHANGED_FILES,
        description="变更文件路径列表",
    )

    """
    变更差异内容
    """
    diff_content: str = Field(
        default="",
        max_length=MAX_DIFF_CHARS,
        description="变更差异内容",
    )

    """
    知识库检索上下文
    """
    knowledge_context: list[KnowledgeContextItem] = Field(
        default_factory=list,
        max_length=MAX_CONTEXT_ITEMS,
        description="知识库检索上下文",
    )

    """
    历史记忆上下文
    """
    memory_context: list[MemoryContextItem] = Field(
        default_factory=list,
        max_length=MAX_CONTEXT_ITEMS,
        description="历史记忆上下文",
    )
