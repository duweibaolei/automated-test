"""
根因分析子 Agent

@Author ByDWL
"""

from app.agents.contracts.enums.agent_type import AgentType
from app.agents.contracts.input.required_inputs import REQUIRED_INPUTS
from app.agents.contracts.tasks.root_cause import RootCauseTaskInput
from app.agents.subagents.base import CapabilitySubAgent
from app.agents.subagents.root_cause.ports import RootCauseCapabilityPort
from app.models.root_cause.result import RootCauseResult


class RootCauseAgent(CapabilitySubAgent[RootCauseTaskInput]):
    """
    根因分析子 Agent
    """

    name = AgentType.ROOT_CAUSE
    required_inputs = frozenset(REQUIRED_INPUTS[AgentType.ROOT_CAUSE])
    input_type = RootCauseTaskInput

    def __init__(self, capability: RootCauseCapabilityPort) -> None:
        """
        初始化子 Agent

        参数：
            capability: 根因分析能力
        """
        self._capability = capability

    async def _invoke(self, task_input: RootCauseTaskInput) -> RootCauseResult:
        """
        调用根因分析能力

        参数：
            task_input: 根因分析入参

        返回：
            RootCauseResult: 根因分析结果
        """
        return await self._capability.analyze(
            task_input.case_name,
            task_input.error_message,
            task_input.execution_log,
        )
