"""
变更摘要子 Agent

@Author ByDWL
"""

from app.agents.contracts.enums.agent_type import AgentType
from app.agents.contracts.input.required_inputs import REQUIRED_INPUTS
from app.agents.contracts.tasks.summary import SummaryTaskInput
from app.agents.subagents.base import CapabilitySubAgent
from app.agents.subagents.summary.ports import SummaryCapabilityPort
from app.models.summary.result import ChangeSummaryResult


class SummaryAgent(CapabilitySubAgent[SummaryTaskInput]):
    """
    变更摘要子 Agent
    """

    name = AgentType.SUMMARY
    required_inputs = frozenset(REQUIRED_INPUTS[AgentType.SUMMARY])
    input_type = SummaryTaskInput

    def __init__(self, capability: SummaryCapabilityPort) -> None:
        """
        初始化子 Agent

        参数：
            capability: 变更摘要能力
        """
        self._capability = capability

    async def _invoke(self, task_input: SummaryTaskInput) -> ChangeSummaryResult:
        """
        调用变更摘要能力

        参数：
            task_input: 变更摘要入参

        返回：
            ChangeSummaryResult: 变更摘要结果
        """
        return await self._capability.generate(task_input.changed_files, task_input.diff_content)
