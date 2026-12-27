"""
用例生成路由

@Author ByDWL
"""

from typing import cast

from fastapi import APIRouter

from app.composition import get_action_dispatcher
from app.dispatch import ActionName
from app.models.case_generation.request import CaseGenerationRequest
from app.models.case_generation.result import CaseGenerationResult
from app.models.common.response import R

router = APIRouter(tags=["用例生成"])


@router.post(
    "/api/case-generation",
    summary="用例生成",
    description="根据页面描述自动生成测试步骤与断言",
    response_model=R[CaseGenerationResult],
)
async def generate_case(request: CaseGenerationRequest) -> R[CaseGenerationResult]:
    """
    生成测试用例

    参数：
        request: 用例生成请求

    返回：
        R[CaseGenerationResult]: 用例生成结果
    """
    result = await get_action_dispatcher().dispatch_model(ActionName.CASE_GENERATION_GENERATE, request)
    return R.success(cast(CaseGenerationResult, result))
