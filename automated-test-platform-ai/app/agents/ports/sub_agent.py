"""
子 Agent 端口

@Author ByDWL
"""

from typing import Protocol

from app.agents.contracts.context import AgentExecutionContext
from app.agents.contracts.enums.agent_type import AgentType
from app.agents.contracts.output.outcome import SubTaskOutcome
from app.agents.contracts.output.plan import SubTask


class SubAgentPort(Protocol):
    """
    子 Agent 协议
    """

    """Agent 类型
    """
    name: AgentType

    """必填参数（camelCase）
    """
    required_inputs: frozenset[str]

    """允许使用的工具名
    """
    allowed_tools: tuple[str, ...]

    async def execute(self, task: SubTask, ctx: AgentExecutionContext) -> SubTaskOutcome:
        """
        执行一个子任务

        参数：
            task: 子任务
            ctx: 执行上下文

        返回：
            SubTaskOutcome: 子任务结果
        """
        ...
