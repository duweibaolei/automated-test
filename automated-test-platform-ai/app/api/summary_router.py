"""
变更摘要路由

@Author ByDWL
"""

from fastapi import APIRouter

from app.composition import get_summary_service
from app.models.response import R
from app.models.summary.request import SummaryRequest
from app.models.summary.result import ChangeSummaryResult

router = APIRouter(
    tags=[
        "变更摘要"
    ]
)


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
    result = await get_summary_service().generate(
        request.changed_files,
        request.diff_content,
        request.knowledge_context,
        request.memory_context,
    )
    return R.success(result)
