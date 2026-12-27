"""
根因分析路由

@Author ByDWL
"""

from typing import cast

from fastapi import APIRouter

from app.composition import get_action_dispatcher
from app.dispatch import ActionName
from app.models.common.response import R
from app.models.root_cause.request import RootCauseRequest
from app.models.root_cause.result import RootCauseResult

router = APIRouter(tags=["根因分析"])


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
    result = await get_action_dispatcher().dispatch_model(ActionName.ROOT_CAUSE_ANALYZE, request)
    return R.success(cast(RootCauseResult, result))
