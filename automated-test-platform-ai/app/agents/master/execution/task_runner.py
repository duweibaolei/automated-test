"""
任务执行器
把「以超时执行一个子任务」抽成可注入协议，测试可替换为计数器实现，避免墙钟依赖。

@Author ByDWL
"""

import asyncio
from typing import Protocol

from app.agents.contracts.context import AgentExecutionContext
from app.agents.contracts.output.outcome import SubTaskOutcome
from app.agents.contracts.output.plan import SubTask
from app.agents.ports.sub_agent import SubAgentPort


class TaskRunner(Protocol):
    """
    任务执行协议
    """

    async def run(
        self,
        agent: SubAgentPort,
        task: SubTask,
        ctx: AgentExecutionContext,
        timeout_seconds: float,
    ) -> SubTaskOutcome:
        """
        执行一个子任务

        参数：
            agent: 子 Agent
            task: 子任务
            ctx: 执行上下文
            timeout_seconds: 超时(秒)

        返回：
            SubTaskOutcome: 子任务结果
        """
        ...


class AsyncioTaskRunner:
    """
    基于 asyncio.wait_for 的执行器
    """

    async def run(
        self,
        agent: SubAgentPort,
        task: SubTask,
        ctx: AgentExecutionContext,
        timeout_seconds: float,
    ) -> SubTaskOutcome:
        """
        执行一个子任务

        参数：
            agent: 子 Agent
            task: 子任务
            ctx: 执行上下文
            timeout_seconds: 超时(秒)

        返回：
            SubTaskOutcome: 子任务结果
        """
        return await asyncio.wait_for(agent.execute(task, ctx), timeout=timeout_seconds)
