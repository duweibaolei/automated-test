"""
意图识别结果模型

@Author ByDWL
"""

from pydantic import Field

from app.agents.contracts.enums.agent_type import AgentType
from app.models.common.base import CamelModel


class IntentDetectionResult(CamelModel):
    """
    意图识别结果
    """

    """识别出的意图（去重且保持顺序）
    """
    intents: list[AgentType] = Field(default_factory=list, description="识别出的意图")

    """是否来自显式 intents
    """
    explicit: bool = Field(default=False, description="是否来自显式意图")

    """识别说明
    """
    reason: str = Field(default="", description="识别说明")
