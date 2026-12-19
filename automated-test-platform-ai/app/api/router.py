"""
API 路由聚合
只负责把各能力的 router 组装为一个 api_router。

@Author ByDWL
"""

from fastapi import APIRouter, Depends

from app.api import (
    agent_router,
    case_generation_router,
    health_router,
    knowledge_router,
    memory_router,
    risk_router,
    root_cause_router,
    summary_router,
)
from app.api.auth import require_service_token

# 全部业务接口统一校验共享令牌，未配置令牌时仅允许回环监听
api_router = APIRouter(dependencies=[Depends(require_service_token)])
api_router.include_router(health_router.router)
api_router.include_router(risk_router.router)
api_router.include_router(summary_router.router)
api_router.include_router(root_cause_router.router)
api_router.include_router(case_generation_router.router)
api_router.include_router(agent_router.router)
api_router.include_router(knowledge_router.router)
api_router.include_router(memory_router.router)
