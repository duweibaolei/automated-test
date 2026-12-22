"""
用例生成动作
把统一动作入参映射为用例生成服务调用。

@Author ByDWL
"""

from typing import cast

from pydantic import BaseModel

from app.dispatch.contracts import ActionDescriptor, ActionName
from app.models.case_generation.request import CaseGenerationRequest
from app.models.case_generation.result import CaseGenerationResult
from app.services.case_generation.service import CaseGenerationService


def build_case_generation_action(service: CaseGenerationService) -> ActionDescriptor:
    """
    构建用例生成动作描述符

    参数：
        service: 用例生成服务

    返回：
        ActionDescriptor: 动作描述符
    """

    async def handle(request: BaseModel) -> BaseModel:
        payload = cast(CaseGenerationRequest, request)
        return await service.generate(
            payload.page_url,
            payload.page_description,
            payload.requirement,
            payload.knowledge_context,
            payload.memory_context,
        )

    return ActionDescriptor(
        action=ActionName.CASE_GENERATION_GENERATE,
        summary="根据页面描述自动生成测试步骤与断言",
        request_model=CaseGenerationRequest,
        response_model=CaseGenerationResult,
        handler=handle,
    )
