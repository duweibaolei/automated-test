"""
Agent 编排路由

@Author ByDWL
"""

from fastapi import APIRouter

from app.agents.contracts.request import AgentRunRequest
from app.agents.contracts.result import AgentRunAccepted, AgentRunResult
from app.composition import get_master_agent
from app.core.constants.api import ResponseCode
from app.models.response import R

router = APIRouter(
    tags=[
        "Agent 编排"
    ]
)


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
    result = await get_master_agent().run(request)
    return R.success(result)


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
    accepted = await get_master_agent().submit(request)
    return R.success(accepted)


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
    result = await get_master_agent().get_run(run_id)
    if result is None:
        return R.error_with_code(ResponseCode.NOT_FOUND, "运行记录不存在")
    return R.success(result)
