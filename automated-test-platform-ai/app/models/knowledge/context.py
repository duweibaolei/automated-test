"""
知识上下文模型

@Author ByDWL
"""

from pydantic import Field

from app.models.common.base import CamelModel


class KnowledgeContextItem(CamelModel):
    """
    知识上下文片段
    由 Java 侧检索后随摘要、风险评估与用例生成请求下发，仅作为 LLM 的参考材料。
    """

    """
    切片ID
    """
    chunk_id: int = Field(..., description="切片ID", examples=[3001])

    """
    文档ID
    """
    document_id: int = Field(..., description="文档ID", examples=[2001])

    """
    文档标题
    """
    document_title: str = Field(default="", description="文档标题", examples=["登录模块说明"])

    """
    切片正文
    """
    content: str = Field(..., description="切片正文", examples=["登录失败时先校验账号状态。"])

    """
    余弦相似度
    """
    score: float = Field(default=0.0, description="余弦相似度", examples=[0.87])
