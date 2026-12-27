"""
健康检查动作
把统一动作入参映射为健康检查服务调用。

@Author ByDWL
"""

from pydantic import BaseModel

from app.dispatch.contracts import ActionDescriptor, ActionName
from app.models.system.health import HealthCheckRequest, HealthResult
from app.services.health.service import HealthService


def build_health_check_action(service: HealthService) -> ActionDescriptor:
    """
    构建健康检查动作描述符

    参数：
        service: 健康检查服务

    返回：
        ActionDescriptor: 动作描述符
    """

    async def handle(_request: BaseModel) -> BaseModel:
        return service.get_health()

    return ActionDescriptor(
        action=ActionName.HEALTH_CHECK,
        summary="检查 AI 服务是否正常运行",
        request_model=HealthCheckRequest,
        response_model=HealthResult,
        handler=handle,
    )
