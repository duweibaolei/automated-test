"""
工具描述符

@Author ByDWL
"""

from collections.abc import Awaitable, Callable, Mapping
from dataclasses import dataclass
from typing import Any

from pydantic import BaseModel

from app.agents.contracts.enums.agent_type import AgentType
from app.core.constants.tools import DEFAULT_TOOL_TIMEOUT_SECONDS

"""
工具处理函数
"""
ToolHandler = Callable[[Mapping[str, Any]], Awaitable[Any]]


@dataclass(frozen=True)
class ToolDescriptor:
    """
    工具描述符
    不可变对象；scopes 决定哪些 Agent 可以使用该工具。
    """

    """工具名称
    """
    name: str

    """工具说明
    """
    description: str

    """允许的 Agent 范围
    """
    scopes: frozenset[AgentType]

    """输入模型
    """
    input_model: type[BaseModel] | None = None

    """输出模型
    """
    output_model: type[BaseModel] | None = None

    """单次超时(秒)
    """
    timeout_seconds: float = DEFAULT_TOOL_TIMEOUT_SECONDS

    """处理函数
    """
    handler: ToolHandler | None = None
