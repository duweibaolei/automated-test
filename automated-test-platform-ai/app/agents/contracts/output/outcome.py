"""
子任务执行结果模型
result 直接复用四个能力的强类型结果模型，出口统一 model_dump(by_alias=True, mode="json")。

@Author ByDWL
"""

from pydantic import Field

from app.agents.contracts.enums.agent_type import AgentType
from app.agents.contracts.enums.task_status import TaskStatus
from app.models.case_generation.result import CaseGenerationResult
from app.models.common.base import CamelModel
from app.models.risk.result import RiskAssessmentResult
from app.models.root_cause.result import RootCauseResult
from app.models.summary.result import ChangeSummaryResult

"""
能力结果联合
"""
CapabilityResult = RiskAssessmentResult | ChangeSummaryResult | RootCauseResult | CaseGenerationResult


class SubTaskError(CamelModel):
    """
    子任务错误
    """

    """错误码（本轮为字符串码，段位待定）
    """
    code: str = Field(..., description="错误码")

    """错误信息
    """
    message: str = Field(..., description="错误信息")

    """是否可重试
    """
    retryable: bool = Field(default=False, description="是否可重试")


class SubTaskOutcome(CamelModel):
    """
    子任务执行结果
    """

    """子任务 ID
    """
    task_id: str = Field(..., description="子任务ID")

    """Agent 类型
    """
    agent_type: AgentType = Field(..., description="Agent类型")

    """执行状态
    """
    status: TaskStatus = Field(..., description="执行状态")

    """能力结果
    """
    result: CapabilityResult | None = Field(default=None, description="能力结果")

    """错误信息
    """
    error: SubTaskError | None = Field(default=None, description="错误信息")

    """耗时(毫秒)
    """
    latency_ms: int = Field(default=0, description="耗时(毫秒)")

    """重试次数
    """
    retry_count: int = Field(default=0, description="重试次数")
