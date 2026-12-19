"""
用例生成路由

@Author ByDWL
"""

from fastapi import APIRouter

from app.composition import get_case_generation_service
from app.models.case_generation.request import CaseGenerationRequest
from app.models.case_generation.result import CaseGenerationResult
from app.models.response import R

router = APIRouter(
    tags=[
        "用例生成"
    ]
)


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
    result = await get_case_generation_service().generate(
        request.page_url,
        request.page_description,
        request.requirement,
        request.knowledge_context,
        request.memory_context,
    )
    return R.success(result)
