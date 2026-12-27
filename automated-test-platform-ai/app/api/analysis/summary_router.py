"""
变更摘要路由

@Author ByDWL
"""

from typing import cast

from fastapi import APIRouter

from app.composition import get_action_dispatcher
from app.dispatch import ActionName
from app.models.common.response import R
from app.models.summary.request import SummaryRequest
from app.models.summary.result import ChangeSummaryResult

router = APIRouter(tags=["变更摘要"])


@router.post(
    "/api/summary",
    summary="变更摘要",
    description="基于代码变更生成变更说明与测试建议",
    response_model=R[ChangeSummaryResult],
)
async def generate_summary(request: SummaryRequest) -> R[ChangeSummaryResult]:
    """
    生成变更摘要

    参数：
        request: 变更摘要请求

    返回：
        R[ChangeSummaryResult]: 变更摘要结果
    """
    result = await get_action_dispatcher().dispatch_model(ActionName.SUMMARY_GENERATE, request)
    return R.success(cast(ChangeSummaryResult, result))
