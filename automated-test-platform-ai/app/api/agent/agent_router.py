"""
Agent 编排路由

@Author ByDWL
"""

from typing import cast

from fastapi import APIRouter

from app.agents.contracts.input.request import AgentRunQuery, AgentRunRequest
from app.agents.contracts.output.result import AgentRunAccepted, AgentRunResult
from app.composition import get_action_dispatcher
from app.dispatch import ActionName
from app.models.common.response import R

router = APIRouter(tags=["Agent 编排"])


@router.post(
    "/api/agent/run",
    summary="同步编排",
    description="识别意图、调度子 Agent 并汇总结果；同一 runId 已存在时返回原结果",
    response_model=R[AgentRunResult],
)
async def run_agent(request: AgentRunRequest) -> R[AgentRunResult]:
    """
    同步编排

    参数：
        request: 编排请求

    返回：
        R[AgentRunResult]: 运行结果
    """
    result = await get_action_dispatcher().dispatch_model(ActionName.AGENT_RUN, request)
    return R.success(cast(AgentRunResult, result))


@router.post(
    "/api/agent/runs",
    summary="异步编排",
    description="立即返回 runId，后台编排；相同 runId 不会重复编排",
    response_model=R[AgentRunAccepted],
)
async def submit_agent_run(request: AgentRunRequest) -> R[AgentRunAccepted]:
    """
    异步编排

    参数：
        request: 编排请求

    返回：
        R[AgentRunAccepted]: 受理结果
    """
    result = await get_action_dispatcher().dispatch_model(ActionName.AGENT_SUBMIT, request)
    return R.success(cast(AgentRunAccepted, result))


@router.get(
    "/api/agent/runs/{run_id}",
    summary="查询编排结果",
    description="按 runId 轮询运行结果",
    response_model=R[AgentRunResult],
)
async def get_agent_run(run_id: str) -> R[AgentRunResult]:
    """
    查询编排结果

    参数：
        run_id: 编排运行 ID

    返回：
        R[AgentRunResult]: 运行结果
    """
    query = AgentRunQuery(run_id=run_id)
    result = await get_action_dispatcher().dispatch_model(ActionName.AGENT_GET_RUN, query)
    return R.success(cast(AgentRunResult, result))
