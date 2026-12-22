"""
API 路由聚合
只负责把各业务域 router 组装为一个 api_router。

@Author ByDWL
"""

from fastapi import APIRouter, Depends

from app.api.actions_router import router as actions_router
from app.api.agent.agent_router import router as agent_router
from app.api.analysis.case_generation_router import router as case_generation_router
from app.api.analysis.risk_router import router as risk_router
from app.api.analysis.root_cause_router import router as root_cause_router
from app.api.analysis.summary_router import router as summary_router
from app.api.infrastructure.auth import require_service_token
from app.api.knowledge.knowledge_router import router as knowledge_router
from app.api.knowledge.memory_router import router as memory_router
from app.api.system.health_router import router as health_router

# 全部业务接口统一校验共享令牌，未配置令牌时仅允许回环监听
api_router = APIRouter(dependencies=[Depends(require_service_token)])
api_router.include_router(actions_router)
api_router.include_router(health_router)
api_router.include_router(risk_router)
api_router.include_router(summary_router)
api_router.include_router(root_cause_router)
api_router.include_router(case_generation_router)
api_router.include_router(agent_router)
api_router.include_router(knowledge_router)
api_router.include_router(memory_router)
