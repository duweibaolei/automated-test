"""
记忆结果模型

@Author ByDWL
"""

from pydantic import Field

from app.models.common.base import CamelModel


class MemoryEmbedResult(CamelModel):
    """
    记忆向量化结果
    """

    """
    向量模型名称（维度与模型的唯一来源）
    """
    embedding_model: str = Field(..., description="向量模型")

    """
    向量维度
    """
    dim: int = Field(..., gt=0, description="向量维度")

    """
    与输入同序的向量（小端 float32 字节的 base64）
    """
    vectors: list[str] = Field(..., description="向量base64列表")


class MemoryHit(CamelModel):
    """
    记忆召回命中项
    """

    """
    记忆ID
    """
    memory_id: int = Field(..., description="记忆ID", examples=[5001])

    """
    余弦相似度
    """
    score: float = Field(..., description="余弦相似度", examples=[0.82])


class MemorySearchResult(CamelModel):
    """
    记忆语义召回结果
    """

    """
    命中列表，按相似度降序
    """
    hits: list[MemoryHit] = Field(..., description="命中列表")

    """
    参与打分的候选数量
    """
    scored_count: int = Field(..., ge=0, description="参与打分的候选数量")

    """
    实际使用的向量模型
    """
    embedding_model: str = Field(..., description="向量模型")
