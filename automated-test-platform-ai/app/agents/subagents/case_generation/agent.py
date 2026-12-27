"""
用例生成子 Agent

@Author ByDWL
"""

from app.agents.contracts.enums.agent_type import AgentType
from app.agents.contracts.input.required_inputs import REQUIRED_INPUTS
from app.agents.contracts.tasks.case_generation import CaseGenerationTaskInput
from app.agents.subagents.base import CapabilitySubAgent
from app.agents.subagents.case_generation.ports import CaseGenerationCapabilityPort
from app.models.case_generation.result import CaseGenerationResult


class CaseGenerationAgent(CapabilitySubAgent[CaseGenerationTaskInput]):
    """
    用例生成子 Agent
    """

    name = AgentType.CASE_GENERATION
    required_inputs = frozenset(REQUIRED_INPUTS[AgentType.CASE_GENERATION])
    input_type = CaseGenerationTaskInput

    def __init__(self, capability: CaseGenerationCapabilityPort) -> None:
        """
        初始化子 Agent

        参数：
            capability: 用例生成能力
        """
        self._capability = capability

    async def _invoke(self, task_input: CaseGenerationTaskInput) -> CaseGenerationResult:
        """
        调用用例生成能力

        参数：
            task_input: 用例生成入参

        返回：
            CaseGenerationResult: 用例生成结果
        """
        return await self._capability.generate(
            task_input.page_url,
            task_input.page_description,
            task_input.requirement,
        )
