"""
变更摘要动作
把统一动作入参映射为变更摘要服务调用。

@Author ByDWL
"""

from typing import cast

from pydantic import BaseModel

from app.dispatch.contracts import ActionDescriptor, ActionName
from app.models.summary.request import SummaryRequest
from app.models.summary.result import ChangeSummaryResult
from app.services.summary.service import SummaryService


def build_summary_action(service: SummaryService) -> ActionDescriptor:
    """
    构建变更摘要动作描述符

    参数：
        service: 变更摘要服务

    返回：
        ActionDescriptor: 动作描述符
    """

    async def handle(request: BaseModel) -> BaseModel:
        payload = cast(SummaryRequest, request)
        return await service.generate(
            payload.changed_files,
            payload.diff_content,
            payload.knowledge_context,
            payload.memory_context,
        )

    return ActionDescriptor(
        action=ActionName.SUMMARY_GENERATE,
        summary="基于代码变更生成变更说明与测试建议",
        request_model=SummaryRequest,
        response_model=ChangeSummaryResult,
        handler=handle,
    )
