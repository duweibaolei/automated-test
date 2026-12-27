"""
健康检查路由

@Author ByDWL
"""

from typing import cast

from fastapi import APIRouter

from app.composition import get_action_dispatcher
from app.dispatch import ActionName
from app.models.common.response import R
from app.models.system.health import HealthCheckRequest, HealthResult

router = APIRouter(tags=["健康检查"])


@router.get(
    "/api/health",
    summary="健康检查",
    description="检查 AI 服务是否正常运行",
    response_model=R[HealthResult],
)
async def health_check() -> R[HealthResult]:
    """
    健康检查

    返回：
        R[HealthResult]: 健康状态
    """
    result = await get_action_dispatcher().dispatch_model(ActionName.HEALTH_CHECK, HealthCheckRequest())
    return R.success(cast(HealthResult, result))
