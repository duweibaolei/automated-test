"""
用例生成子 Agent

@Author ByDWL
"""

import time

from app.agents.contracts.context import AgentExecutionContext
from app.agents.contracts.enums.agent_type import AgentType
from app.agents.contracts.enums.task_status import TaskStatus
from app.agents.contracts.outcome import SubTaskOutcome
from app.agents.contracts.plan import SubTask
from app.agents.contracts.required_inputs import REQUIRED_INPUTS
from app.agents.contracts.tasks.case_generation import CaseGenerationTaskInput
from app.agents.subagents.case_generation.ports import CaseGenerationCapabilityPort
from app.utils.timing import elapsed_ms


class CaseGenerationAgent:
    """
    用例生成子 Agent
    """

    name = AgentType.CASE_GENERATION
    required_inputs = frozenset(REQUIRED_INPUTS[AgentType.CASE_GENERATION])
    allowed_tools: tuple[str, ...] = ()

    def __init__(self, capability: CaseGenerationCapabilityPort) -> None:
        """
        初始化子 Agent

        参数：
            capability: 用例生成能力
        """
        self._capability = capability

    async def execute(self, task: SubTask, ctx: AgentExecutionContext) -> SubTaskOutcome:
        """
        执行用例生成

        参数：
            task: 子任务
            ctx: 执行上下文

        返回：
            SubTaskOutcome: 子任务结果

        异常：
            TypeError: 入参类型不匹配
        """
        started = time.perf_counter()
        task_input = task.inputs
        if not isinstance(task_input, CaseGenerationTaskInput):
            raise TypeError(f"{self.name.value} 的输入类型不符合预期")
        result = await self._capability.generate(
            task_input.page_url,
            task_input.page_description,
            task_input.requirement,
        )
        return SubTaskOutcome(
            task_id=task.task_id,
            agent_type=self.name,
            status=TaskStatus.SUCCESS,
            result=result,
            latency_ms=elapsed_ms(started),
        )
