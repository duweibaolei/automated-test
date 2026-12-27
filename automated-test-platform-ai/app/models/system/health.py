"""
健康检查结果模型

@Author ByDWL
"""

from pydantic import Field

from app.models.common.base import CamelModel
from app.models.enums.llm.llm_mode import LLMMode
from app.models.enums.system.service_status import ServiceStatus


class HealthCheckRequest(CamelModel):
    """
    健康检查请求（无入参）
    """


class HealthResult(CamelModel):
    """
    健康检查结果
    """

    """
    服务状态
    """
    status: ServiceStatus = Field(..., description="服务状态")

    """
    服务版本
    """
    version: str = Field(..., description="服务版本")

    """
    LLM 模式
    """
    llm_mode: LLMMode = Field(..., description="LLM 模式")

    """
    降级或不可用原因
    """
    reasons: list[str] = Field(
        default_factory=list,
        description="降级或不可用原因",
        examples=[["Embedding 已启用但缺少 EMBEDDING_MODEL"]],
    )
