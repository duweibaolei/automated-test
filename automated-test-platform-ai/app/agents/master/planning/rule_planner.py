"""
规则任务计划
包装 planner.build_plan 纯函数，作为 LLM 分支的降级路径与默认实现。

@Author ByDWL
"""

from app.agents.contracts.context import AgentContext
from app.agents.contracts.enums.agent_type import AgentType
from app.agents.contracts.input.request import AgentRunRequest
from app.agents.contracts.output.plan import TaskPlan
from app.agents.master.planning.planner import build_plan


class RuleTaskPlanner:
    """
    规则任务计划
    """

    async def build(
        self,
        intents: list[AgentType],
        request: AgentRunRequest,
        context: AgentContext,
    ) -> TaskPlan:
        """
        按意图顺序生成计划
        直接复用 build_plan 纯函数，不填 depends_on。

        参数：
            intents: 已识别的意图集合（调用方已去重）
            request: 编排请求
            context: 短期上下文

        返回：
            TaskPlan: 任务计划
        """
        return build_plan(intents, request, context)
