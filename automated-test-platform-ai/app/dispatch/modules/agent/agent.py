"""
Agent 编排动作
把统一动作入参映射为总 Agent 的同步编排、异步受理与结果查询。

@Author ByDWL
"""

from typing import cast

from pydantic import BaseModel

from app.agents.contracts.input.request import AgentRunQuery, AgentRunRequest
from app.agents.contracts.output.result import AgentRunAccepted, AgentRunResult
from app.agents.master.agent import MasterAgent
from app.dispatch.contracts import ActionDescriptor, ActionName
from app.dispatch.errors import ActionResourceNotFoundError


def build_agent_run_action(master: MasterAgent) -> ActionDescriptor:
    """
    构建同步编排动作描述符

    参数：
        master: 总 Agent

    返回：
        ActionDescriptor: 动作描述符
    """

    async def handle(request: BaseModel) -> BaseModel:
        return await master.run(cast(AgentRunRequest, request))

    return ActionDescriptor(
        action=ActionName.AGENT_RUN,
        summary="识别意图、调度子 Agent 并汇总结果；同一 runId 已存在时返回原结果",
        request_model=AgentRunRequest,
        response_model=AgentRunResult,
        handler=handle,
    )


def build_agent_submit_action(master: MasterAgent) -> ActionDescriptor:
    """
    构建异步编排动作描述符

    参数：
        master: 总 Agent

    返回：
        ActionDescriptor: 动作描述符
    """

    async def handle(request: BaseModel) -> BaseModel:
        return await master.submit(cast(AgentRunRequest, request))

    return ActionDescriptor(
        action=ActionName.AGENT_SUBMIT,
        summary="立即返回 runId，后台编排；相同 runId 不会重复编排",
        request_model=AgentRunRequest,
        response_model=AgentRunAccepted,
        handler=handle,
    )


def build_agent_get_run_action(master: MasterAgent) -> ActionDescriptor:
    """
    构建查询编排结果动作描述符

    参数：
        master: 总 Agent

    返回：
        ActionDescriptor: 动作描述符
    """

    async def handle(request: BaseModel) -> BaseModel:
        payload = cast(AgentRunQuery, request)
        result = await master.get_run(payload.run_id)
        if result is None:
            raise ActionResourceNotFoundError("运行记录不存在")
        return result

    return ActionDescriptor(
        action=ActionName.AGENT_GET_RUN,
        summary="按 runId 轮询运行结果",
        request_model=AgentRunQuery,
        response_model=AgentRunResult,
        handler=handle,
    )
