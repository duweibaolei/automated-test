"""
知识库结果模型

@Author ByDWL
"""

from pydantic import Field

from app.models.common.base import CamelModel


class KnowledgeChunk(CamelModel):
    """
    入库切片结果
    """

    """
    切片序号，从 0 开始
    """
    chunk_index: int = Field(..., ge=0, description="切片序号", examples=[0])

    """
    切片文本
    """
    content: str = Field(..., description="切片文本")

    """
    切片内容 SHA-256（小写十六进制）
    """
    content_checksum: str = Field(..., description="切片内容校验和")

    """
    切片向量（小端 float32 字节的 base64）
    """
    embedding: str = Field(..., description="切片向量base64")


class KnowledgePrepareResult(CamelModel):
    """
    知识文档入库准备结果
    """

    """
    文档内容 SHA-256（小写十六进制），Java 侧用于幂等判断
    """
    document_checksum: str = Field(..., description="文档内容校验和")

    """
    文档字符数
    """
    char_count: int = Field(..., ge=0, description="文档字符数")

    """
    切片数量
    """
    chunk_count: int = Field(..., ge=0, description="切片数量")

    """
    向量模型名称（维度与模型的唯一来源）
    """
    embedding_model: str = Field(..., description="向量模型")

    """
    向量维度
    """
    dim: int = Field(..., gt=0, description="向量维度")

    """
    切片列表
    """
    chunks: list[KnowledgeChunk] = Field(..., description="切片列表")


class KnowledgeHit(CamelModel):
    """
    检索命中项
    """

    """
    切片ID
    """
    chunk_id: int = Field(..., description="切片ID", examples=[3001])

    """
    余弦相似度
    """
    score: float = Field(..., description="余弦相似度", examples=[0.82])


class KnowledgeSearchResult(CamelModel):
    """
    知识检索结果
    """

    """
    命中列表，按相似度降序
    """
    hits: list[KnowledgeHit] = Field(..., description="命中列表")

    """
    参与打分的候选数量
    """
    scored_count: int = Field(..., ge=0, description="参与打分的候选数量")

    """
    实际使用的向量模型
    """
    embedding_model: str = Field(..., description="向量模型")
