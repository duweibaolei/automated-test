"""
Agent 运行结果模型

@Author ByDWL
"""

from pydantic import Field

from app.agents.contracts.enums.agent_type import AgentType
from app.agents.contracts.enums.run_status import RunStatus
from app.agents.contracts.memory import MemoryCandidate, ToolCallRecord
from app.agents.contracts.output.outcome import SubTaskError, SubTaskOutcome
from app.models.common.base import CamelModel


class AgentRunResult(CamelModel):
    """
    Agent 运行结果
    失败终态通过 status=FAILED 与 errors 表达，不向 HTTP 层抛异常；运行记录按 TTL 保留，
    GET 轮询可读到终态。
    """

    """编排运行 ID
    """
    run_id: str = Field(..., description="编排运行ID")

    """会话 ID
    """
    session_id: str = Field(default="", description="会话ID")

    """运行状态
    """
    status: RunStatus = Field(default=RunStatus.RUNNING, description="运行状态")

    """确定性摘要文本
    """
    summary: str = Field(default="", description="摘要文本")

    """识别出的意图
    """
    intents: list[AgentType] = Field(default_factory=list, description="识别出的意图")

    """子任务结果
    """
    results: list[SubTaskOutcome] = Field(default_factory=list, description="子任务结果")

    """错误列表
    """
    errors: list[SubTaskError] = Field(default_factory=list, description="错误列表")

    """记忆候选
    """
    memory_candidates: list[MemoryCandidate] = Field(
        default_factory=list, description="记忆候选"
    )

    """工具调用留痕
    """
    tool_calls: list[ToolCallRecord] = Field(default_factory=list, description="工具调用留痕")

    """总耗时(毫秒)
    """
    elapsed_ms: int = Field(default=0, description="总耗时(毫秒)")

    """LLM 模型版本（未启用时为 null）
    """
    model_version: str | None = Field(default=None, description="LLM模型版本")


class AgentRunAccepted(CamelModel):
    """
    异步编排受理结果
    """

    """编排运行 ID
    """
    run_id: str = Field(..., description="编排运行ID")

    """当前状态
    """
    status: RunStatus = Field(default=RunStatus.RUNNING, description="当前状态")
