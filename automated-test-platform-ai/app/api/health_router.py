"""
健康检查路由

@Author ByDWL
"""

from fastapi import APIRouter

from app.composition import get_health_service
from app.models.health import HealthResult
from app.models.response import R

router = APIRouter(
    tags=[
        "健康检查"
    ]
)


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
    return R.success(get_health_service().get_health())
