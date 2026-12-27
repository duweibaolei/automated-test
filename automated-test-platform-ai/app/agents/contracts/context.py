"""
上下文契约
短期上下文只在进程内使用，要求单 worker、单副本部署；多副本需替换为共享存储实现同一 Port。

@Author ByDWL
"""

from typing import Any

from pydantic import Field

from app.agents.contracts.enums.agent_type import AgentType
from app.agents.contracts.output.outcome import SubTaskOutcome
from app.models.common.base import CamelModel


class ContextTurn(CamelModel):
    """
    上下文轮次
    """

    """角色
    """
    role: str = Field(..., description="角色")

    """内容
    """
    content: str = Field(default="", description="内容")

    """Agent 类型
    """
    agent_type: str | None = Field(default=None, description="Agent类型")


class AgentContext(CamelModel):
    """
    Agent 短期上下文
    """

    """会话 ID
    """
    session_id: str = Field(default="", description="会话ID")

    """最近轮次
    """
    turns: list[ContextTurn] = Field(default_factory=list, description="最近轮次")

    """上次已解析入参（camelCase）
    """
    last_inputs: dict[str, Any] = Field(default_factory=dict, description="上次已解析入参")

    """上次识别出的意图
    """
    last_intents: list[AgentType] = Field(default_factory=list, description="上次识别出的意图")


class ContextUpdate(CamelModel):
    """
    上下文写回
    """

    """会话 ID
    """
    session_id: str = Field(..., description="会话ID")

    """用户输入
    """
    user_text: str = Field(default="", description="用户输入")

    """Agent 摘要
    """
    agent_summary: str = Field(default="", description="Agent摘要")

    """本次解析出的入参（camelCase）
    """
    resolved_inputs: dict[str, Any] = Field(default_factory=dict, description="本次解析出的入参")

    """本次识别出的意图
    """
    resolved_intents: list[AgentType] = Field(
        default_factory=list, description="本次识别出的意图"
    )


class AgentExecutionContext(CamelModel):
    """
    子 Agent 执行上下文
    upstream 只承载已完成的显式数据，不传对象引用，避免子 Agent 之间耦合。
    """

    """会话 ID
    """
    session_id: str = Field(default="", description="会话ID")

    """短期上下文快照
    """
    context: AgentContext = Field(default_factory=AgentContext, description="短期上下文")

    """上游子任务结果
    """
    upstream: dict[str, SubTaskOutcome] = Field(default_factory=dict, description="上游子任务结果")
