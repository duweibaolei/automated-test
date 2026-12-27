"""
任务计划生成端口

@Author ByDWL
"""

from typing import Protocol

from app.agents.contracts.context import AgentContext
from app.agents.contracts.enums.agent_type import AgentType
from app.agents.contracts.input.request import AgentRunRequest
from app.agents.contracts.output.plan import TaskPlan


class TaskPlannerPort(Protocol):
    """
    任务计划生成协议
    LLM 分支为异步实现，因此定义为异步接口。
    """

    async def build(
        self,
        intents: list[AgentType],
        request: AgentRunRequest,
        context: AgentContext,
    ) -> TaskPlan:
        """
        生成任务计划

        参数：
            intents: 已识别的意图集合（调用方已去重）
            request: 编排请求
            context: 短期上下文

        返回：
            TaskPlan: 任务计划
        """
        ...
