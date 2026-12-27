"""
记忆与工具调用契约
AI 只产出记忆素材，source_id / confidence / hit_count 由 Java 侧决定；工具调用留痕按 runId
串联一次编排。

@Author ByDWL
"""

from pydantic import Field

from app.agents.contracts.enums.agent_type import AgentType
from app.agents.contracts.enums.tool_call_status import ToolCallStatus
from app.models.common.base import CamelModel


class MemoryCandidate(CamelModel):
    """
    记忆候选
    """

    """记忆类型
    """
    memory_type: str = Field(..., description="记忆类型")

    """来源类型
    """
    source_type: str = Field(..., description="来源类型")

    """模式键
    """
    pattern_key: str = Field(default="", description="模式键")

    """模式值
    """
    pattern_value: str = Field(default="", description="模式值")


class ToolCallRecord(CamelModel):
    """
    工具调用留痕
    """

    """编排运行 ID
    """
    run_id: str = Field(default="", description="编排运行ID")

    """会话 ID
    """
    session_id: str = Field(default="", description="会话ID")

    """Agent 类型
    """
    agent_type: AgentType | None = Field(default=None, description="Agent类型")

    """工具名称
    """
    tool_name: str = Field(..., description="工具名称")

    """输入哈希
    """
    input_hash: str = Field(default="", description="输入哈希")

    """输出哈希
    """
    output_hash: str = Field(default="", description="输出哈希")

    """耗时(毫秒)
    """
    latency_ms: int = Field(default=0, description="耗时(毫秒)")

    """调用状态
    """
    status: ToolCallStatus = Field(default=ToolCallStatus.SUCCESS, description="调用状态")

    """错误信息
    """
    error_message: str | None = Field(default=None, description="错误信息")
