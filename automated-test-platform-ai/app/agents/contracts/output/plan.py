"""
子任务计划模型
SubTask.inputs 使用按 agent_type 判别的联合模型，避免裸 dict 与枚举序列化歧义。

@Author ByDWL
"""

from typing import Annotated

from pydantic import Field

from app.agents.contracts.enums.agent_type import AgentType
from app.agents.contracts.tasks.case_generation import CaseGenerationTaskInput
from app.agents.contracts.tasks.risk import RiskTaskInput
from app.agents.contracts.tasks.root_cause import RootCauseTaskInput
from app.agents.contracts.tasks.summary import SummaryTaskInput
from app.models.common.base import CamelModel

"""
子任务入参联合
"""
TaskInput = Annotated[
    RiskTaskInput | SummaryTaskInput | RootCauseTaskInput | CaseGenerationTaskInput,
    Field(discriminator="agent_type"),
]


class SubTask(CamelModel):
    """
    子任务
    """

    """子任务 ID
    """
    task_id: str = Field(..., description="子任务ID")

    """Agent 类型
    """
    agent_type: AgentType = Field(..., description="Agent类型")

    """依赖的子任务 ID
    """
    depends_on: list[str] = Field(default_factory=list, description="依赖的子任务ID")

    """强类型入参
    """
    inputs: TaskInput = Field(..., description="子任务入参")

    """缺失的必填参数（camelCase）
    """
    missing_inputs: list[str] = Field(default_factory=list, description="缺失的必填参数")


class TaskPlan(CamelModel):
    """
    任务计划
    """

    """会话 ID
    """
    session_id: str = Field(default="", description="会话ID")

    """子任务列表
    """
    tasks: list[SubTask] = Field(default_factory=list, description="子任务列表")
