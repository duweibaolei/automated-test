"""
风险评估子 Agent

@Author ByDWL
"""

from app.agents.contracts.enums.agent_type import AgentType
from app.agents.contracts.input.required_inputs import REQUIRED_INPUTS
from app.agents.contracts.tasks.risk import RiskTaskInput
from app.agents.subagents.base import CapabilitySubAgent
from app.agents.subagents.risk.ports import RiskCapabilityPort
from app.models.risk.result import RiskAssessmentResult


class RiskAgent(CapabilitySubAgent[RiskTaskInput]):
    """
    风险评估子 Agent
    """

    name = AgentType.RISK_ANALYSIS
    required_inputs = frozenset(REQUIRED_INPUTS[AgentType.RISK_ANALYSIS])
    input_type = RiskTaskInput

    def __init__(self, capability: RiskCapabilityPort) -> None:
        """
        初始化子 Agent

        参数：
            capability: 风险评估能力
        """
        self._capability = capability

    async def _invoke(self, task_input: RiskTaskInput) -> RiskAssessmentResult:
        """
        调用风险评估能力

        参数：
            task_input: 风险评估入参

        返回：
            RiskAssessmentResult: 风险评估结果
        """
        return await self._capability.assess(task_input.changed_files, task_input.change_description)
