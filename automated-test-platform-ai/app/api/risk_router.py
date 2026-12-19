"""
风险评估路由

@Author ByDWL
"""

from fastapi import APIRouter

from app.composition import get_risk_service
from app.models.response import R
from app.models.risk.request import RiskAssessmentRequest
from app.models.risk.result import RiskAssessmentResult

router = APIRouter(
    tags=[
        "风险评估"
    ]
)


@router.post(
    "/api/risk-assessment",
    summary="风险评估",
    description="基于代码变更分析结果进行风险评估",
    response_model=R[RiskAssessmentResult],
)
async def assess_risk(request: RiskAssessmentRequest) -> R[RiskAssessmentResult]:
    """
    风险评估

    参数：
        request: 风险评估请求

    返回：
        R[RiskAssessmentResult]: 风险评估结果
    """
    result = await get_risk_service().assess(
        request.changed_files,
        request.change_description,
        request.knowledge_context,
        request.memory_context,
    )
    return R.success(result)
