"""
风险评估请求模型

@Author ByDWL
"""

from typing import Annotated

from pydantic import Field

from app.core.constants.api.limits import (
    MAX_CHANGE_DESCRIPTION_CHARS,
    MAX_CHANGED_FILES,
    MAX_CONTEXT_ITEMS,
    MAX_PATH_CHARS,
)
from app.models.common.base import CamelModel
from app.models.knowledge.context import KnowledgeContextItem
from app.models.memory.context import MemoryContextItem


class RiskAssessmentRequest(CamelModel):
    """
    风险评估请求
    """

    """
    变更文件路径列表
    """
    changed_files: list[Annotated[str, Field(max_length=MAX_PATH_CHARS)]] = Field(
        ...,
        min_length=1,
        max_length=MAX_CHANGED_FILES,
        description="变更文件路径列表",
        examples=[["src/main/java/com/dwl/service/UserService.java"]],
    )

    """
    变更描述
    """
    change_description: str = Field(
        default="",
        max_length=MAX_CHANGE_DESCRIPTION_CHARS,
        description="变更描述",
        examples=["修改了用户登录逻辑"],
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
