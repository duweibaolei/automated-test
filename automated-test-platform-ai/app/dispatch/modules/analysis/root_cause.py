"""
根因分析动作
把统一动作入参映射为根因分析服务调用。

@Author ByDWL
"""

from typing import cast

from pydantic import BaseModel

from app.dispatch.contracts import ActionDescriptor, ActionName
from app.models.root_cause.request import RootCauseRequest
from app.models.root_cause.result import RootCauseResult
from app.services.root_cause.service import RootCauseService


def build_root_cause_action(service: RootCauseService) -> ActionDescriptor:
    """
    构建根因分析动作描述符

    参数：
        service: 根因分析服务

    返回：
        ActionDescriptor: 动作描述符
    """

    async def handle(request: BaseModel) -> BaseModel:
        payload = cast(RootCauseRequest, request)
        return await service.analyze(
            payload.case_name,
            payload.error_message,
            payload.execution_log,
        )

    return ActionDescriptor(
        action=ActionName.ROOT_CAUSE_ANALYZE,
        summary="分析失败用例的可能原因",
        request_model=RootCauseRequest,
        response_model=RootCauseResult,
        handler=handle,
    )
