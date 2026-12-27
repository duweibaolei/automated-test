"""
用例生成请求模型

@Author ByDWL
"""

from pydantic import Field

from app.core.constants.api.limits import (
    MAX_CONTEXT_ITEMS,
    MAX_PAGE_DESCRIPTION_CHARS,
    MAX_PAGE_URL_CHARS,
    MAX_REQUIREMENT_CHARS,
)
from app.models.common.base import CamelModel
from app.models.knowledge.context import KnowledgeContextItem
from app.models.memory.context import MemoryContextItem


class CaseGenerationRequest(CamelModel):
    """
    用例生成请求
    """

    """
    页面URL
    """
    page_url: str = Field(
        ...,
        min_length=1,
        max_length=MAX_PAGE_URL_CHARS,
        description="页面URL",
        examples=["https://example.com/login"],
    )

    """
    页面描述
    """
    page_description: str = Field(
        ...,
        min_length=1,
        max_length=MAX_PAGE_DESCRIPTION_CHARS,
        description="页面描述",
        examples=["用户登录页面，包含用户名、密码输入框和登录按钮"],
    )

    """
    测试需求描述
    """
    requirement: str = Field(
        default="",
        max_length=MAX_REQUIREMENT_CHARS,
        description="测试需求描述",
        examples=["验证用户登录功能的各种场景"],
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
