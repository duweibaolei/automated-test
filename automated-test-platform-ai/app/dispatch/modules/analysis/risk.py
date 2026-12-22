"""
风险评估动作
把统一动作入参映射为风险评估服务调用。

@Author ByDWL
"""

from typing import cast

from pydantic import BaseModel

from app.dispatch.contracts import ActionDescriptor, ActionName
from app.models.risk.request import RiskAssessmentRequest
from app.models.risk.result import RiskAssessmentResult
from app.services.risk.service import RiskService


def build_risk_assess_action(service: RiskService) -> ActionDescriptor:
    """
    构建风险评估动作描述符

    参数：
        service: 风险评估服务

    返回：
        ActionDescriptor: 动作描述符
    """

    async def handle(request: BaseModel) -> BaseModel:
        payload = cast(RiskAssessmentRequest, request)
        return await service.assess(
            payload.changed_files,
            payload.change_description,
            payload.knowledge_context,
            payload.memory_context,
        )

    return ActionDescriptor(
        action=ActionName.RISK_ASSESS,
        summary="基于代码变更分析结果进行风险评估",
        request_model=RiskAssessmentRequest,
        response_model=RiskAssessmentResult,
        handler=handle,
    )
