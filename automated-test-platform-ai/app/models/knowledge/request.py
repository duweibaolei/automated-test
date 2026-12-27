"""
知识库请求模型

@Author ByDWL
"""

from pydantic import Field

from app.core.constants.api.limits import (
    MAX_KNOWLEDGE_CANDIDATES,
    MAX_KNOWLEDGE_CONTENT_CHARS,
    MAX_QUERY_CHARS,
)
from app.models.common.base import CamelModel


class KnowledgePrepareRequest(CamelModel):
    """
    知识文档入库准备请求
    Java 侧已负责建库、取号与幂等；本请求只携带需要计算的内容与追踪标识。
    """

    """
    知识库ID
    """
    knowledge_base_id: int = Field(..., description="知识库ID", examples=[1001])

    """
    文档ID（Java 侧雪花ID）
    """
    document_id: int = Field(..., description="文档ID", examples=[2001])

    """
    文档标题
    """
    title: str = Field(default="", description="文档标题", examples=["登录模块说明"])

    """
    来源类型：manual/upload/url/case/defect/doc
    """
    source_type: str = Field(
        default="manual",
        description="来源类型",
        examples=["manual"],
    )

    """
    来源地址
    """
    source_uri: str = Field(default="", description="来源地址", examples=["https://example.com/doc"])

    """
    文档正文
    """
    content: str = Field(
        ...,
        min_length=1,
        max_length=MAX_KNOWLEDGE_CONTENT_CHARS,
        description="文档正文",
        examples=["登录模块支持账号密码与短信验证码两种方式。"],
    )


class KnowledgeCandidate(CamelModel):
    """
    检索候选切片
    Java 从知识库存储读出后随请求下发；embedding 为小端 float32 字节的 base64。
    """

    """
    切片ID
    """
    chunk_id: int = Field(..., description="切片ID", examples=[3001])

    """
    向量维度
    """
    dim: int = Field(..., gt=0, description="向量维度", examples=[768])

    """
    向量（小端 float32 字节的 base64）
    """
    embedding: str = Field(..., min_length=1, description="向量base64")


class KnowledgeSearchRequest(CamelModel):
    """
    知识检索请求
    """

    """
    查询文本
    """
    query: str = Field(
        ...,
        min_length=1,
        max_length=MAX_QUERY_CHARS,
        description="查询文本",
        examples=["登录失败如何排查"],
    )

    """
    返回条数上限
    """
    top_k: int = Field(default=5, ge=1, le=100, description="返回条数上限", examples=[5])

    """
    相似度阈值，低于该值不返回
    """
    threshold: float = Field(default=0.0, ge=-1.0, le=1.0, description="相似度阈值")

    """
    期望的向量模型；非空时与本地配置不一致直接拒绝
    """
    embedding_model: str = Field(default="", description="期望向量模型")

    """
    候选切片列表；规模化切换到向量库后可省略
    """
    candidates: list[KnowledgeCandidate] = Field(
        default_factory=list,
        max_length=MAX_KNOWLEDGE_CANDIDATES,
        description="候选切片列表",
    )
