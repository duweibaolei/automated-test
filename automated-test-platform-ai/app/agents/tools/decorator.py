"""
工具声明式注册
装饰器只把描述符挂到处理函数上，不在 import 期修改全局状态；发现由 builtin 模块显式列出。

@Author ByDWL
"""

from collections.abc import Callable
from typing import cast

from pydantic import BaseModel

from app.agents.contracts.enums.agent_type import AgentType
from app.agents.tools.descriptor import ToolDescriptor, ToolHandler
from app.core.constants.tools import DEFAULT_TOOL_TIMEOUT_SECONDS

"""
描述符挂载属性名
"""
TOOL_DESCRIPTOR_ATTR = "__tool_descriptor__"


def register_tool(
    *,
    name: str,
    scopes: frozenset[AgentType],
    description: str = "",
    input_model: type[BaseModel] | None = None,
    output_model: type[BaseModel] | None = None,
    timeout_seconds: float = DEFAULT_TOOL_TIMEOUT_SECONDS,
) -> Callable[[ToolHandler], ToolHandler]:
    """
    工具注册装饰器

    参数：
        name: 工具名称
        scopes: 允许的 Agent 范围
        description: 工具说明
        input_model: 输入模型
        output_model: 输出模型
        timeout_seconds: 单次超时(秒)

    返回：
        Callable[[ToolHandler], ToolHandler]: 装饰器
    """

    def decorator(handler: ToolHandler) -> ToolHandler:
        descriptor = ToolDescriptor(
            name=name,
            description=description,
            scopes=scopes,
            input_model=input_model,
            output_model=output_model,
            timeout_seconds=timeout_seconds,
            handler=handler,
        )
        setattr(handler, TOOL_DESCRIPTOR_ATTR, descriptor)
        return handler

    return decorator


def collect_tools(*handlers: ToolHandler) -> tuple[ToolDescriptor, ...]:
    """
    收集已注册工具的描述符

    参数：
        *handlers: 已注册的处理函数

    返回：
        tuple[ToolDescriptor, ...]: 工具描述符
    """
    return tuple(cast(ToolDescriptor, getattr(handler, TOOL_DESCRIPTOR_ATTR)) for handler in handlers)
