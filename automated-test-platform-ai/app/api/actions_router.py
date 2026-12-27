"""
统一动作路由
提供动作目录查询与统一的动作调度入口，调用方可通过动作名与载荷访问全部业务模块。

@Author ByDWL
"""

from typing import Any

from fastapi import APIRouter
from pydantic import BaseModel

from app.composition import get_action_dispatcher
from app.dispatch import ActionCatalog, ActionRequest
from app.models.common.response import R

router = APIRouter(tags=["统一动作"])


@router.get(
    "/api/actions",
    summary="动作目录",
    description="列出全部已注册动作及其所属模块、请求与响应模型",
    response_model=R[ActionCatalog],
)
async def list_actions() -> R[ActionCatalog]:
    """
    查询动作目录

    返回：
        R[ActionCatalog]: 动作目录
    """
    catalog = await get_action_dispatcher().catalog()
    return R.success(catalog)


@router.post(
    "/api/actions",
    summary="统一动作调度",
    description="按 action 与 payload 统一调度业务动作并返回动作结果",
    response_model=R[dict[str, Any]],
)
async def dispatch_action(request: ActionRequest) -> R[dict[str, Any]]:
    """
    统一调度动作

    参数：
        request: 动作请求

    返回：
        R[dict[str, Any]]: 动作结果（camelCase 字段）
    """
    result: BaseModel = await get_action_dispatcher().dispatch(request.action, request.payload)
    return R.success(result.model_dump(by_alias=True, mode="json"))
