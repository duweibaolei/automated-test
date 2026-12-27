"""
记忆上下文模型

@Author ByDWL
"""

from pydantic import Field

from app.models.common.base import CamelModel


class MemoryContextItem(CamelModel):
    """
    记忆上下文片段
    由 Java 侧语义召回后随摘要、风险评估与用例生成请求下发，仅作为 LLM 的历史经验参考。
    """

    """
    记忆ID
    """
    memory_id: int = Field(..., description="记忆ID", examples=[5001])

    """
    记忆类型
    """
    memory_type: str = Field(default="", description="记忆类型", examples=["risk_assessment"])

    """
    来源类型
    """
    source_type: str = Field(default="", description="来源类型", examples=["risk_analysis"])

    """
    模式键
    """
    pattern_key: str = Field(default="", description="模式键", examples=["high"])

    """
    模式值
    """
    pattern_value: str = Field(
        default="",
        description="模式值",
        examples=["高风险变更需补充回归用例。"],
    )

    """
    置信度
    """
    confidence: float = Field(default=0.5, description="置信度", examples=[0.7])

    """
    余弦相似度
    """
    score: float = Field(default=0.0, description="余弦相似度", examples=[0.82])
