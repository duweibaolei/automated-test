"""
记忆请求模型

@Author ByDWL
"""

from typing import Annotated

from pydantic import Field

from app.core.constants.api.limits import (
    MAX_MEMORY_CANDIDATES,
    MAX_MEMORY_TEXT_CHARS,
    MAX_MEMORY_TEXTS,
    MAX_QUERY_CHARS,
)
from app.models.common.base import CamelModel


class MemoryEmbedRequest(CamelModel):
    """
    记忆文本向量化请求
    只承载待向量化文本；记忆的落库、去重与置信度由 Java 侧决定。
    """

    """
    待向量化文本列表
    """
    texts: list[Annotated[str, Field(max_length=MAX_MEMORY_TEXT_CHARS)]] = Field(
        ...,
        min_length=1,
        max_length=MAX_MEMORY_TEXTS,
        description="待向量化文本列表",
        examples=[["高风险 | 高风险变更需补充回归用例。"]],
    )


class MemoryEmbedCandidate(CamelModel):
    """
    记忆检索候选向量
    Java 从 agent_memory 读出后随请求下发；embedding 为小端 float32 字节的 base64。
    """

    """
    记忆ID
    """
    memory_id: int = Field(..., description="记忆ID", examples=[5001])

    """
    向量维度
    """
    dim: int = Field(..., gt=0, description="向量维度", examples=[1024])

    """
    向量（小端 float32 字节的 base64）
    """
    embedding: str = Field(..., min_length=1, description="向量base64")


class MemorySearchRequest(CamelModel):
    """
    记忆语义召回请求
    """

    """
    查询文本
    """
    query: str = Field(
        ...,
        min_length=1,
        max_length=MAX_QUERY_CHARS,
        description="查询文本",
        examples=["本次变更有登录模块重构"],
    )

    """
    返回条数上限
    """
    top_k: int = Field(default=3, ge=1, le=100, description="返回条数上限", examples=[3])

    """
    相似度阈值，低于该值不返回
    """
    threshold: float = Field(default=0.6, ge=-1.0, le=1.0, description="相似度阈值")

    """
    期望的向量模型；非空时与本地配置不一致直接拒绝
    """
    embedding_model: str = Field(default="", description="期望向量模型")

    """
    候选记忆列表
    """
    candidates: list[MemoryEmbedCandidate] = Field(
        default_factory=list,
        max_length=MAX_MEMORY_CANDIDATES,
        description="候选记忆列表",
    )
