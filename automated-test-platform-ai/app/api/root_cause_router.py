"""
根因分析路由

@Author ByDWL
"""

from fastapi import APIRouter

from app.composition import get_root_cause_service
from app.models.response import R
from app.models.root_cause.request import RootCauseRequest
from app.models.root_cause.result import RootCauseResult

router = APIRouter(
    tags=[
        "根因分析"
    ]
)


@router.post(
    "/api/root-cause",
    summary="根因分析",
    description="分析失败用例的可能原因",
    response_model=R[RootCauseResult],
)
async def analyze_root_cause(request: RootCauseRequest) -> R[RootCauseResult]:
    """
    根因分析

    参数：
        request: 根因分析请求

    返回：
        R[RootCauseResult]: 根因分析结果
    """
    result = await get_root_cause_service().analyze(
        request.case_name,
        request.error_message,
        request.execution_log,
    )
    return R.success(result)
