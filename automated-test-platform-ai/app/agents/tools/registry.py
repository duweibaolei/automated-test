"""
工具注册表

@Author ByDWL
"""

from collections.abc import Iterable, Mapping
from dataclasses import dataclass
from types import MappingProxyType

from app.agents.contracts.enums.agent_type import AgentType
from app.agents.tools.descriptor import ToolDescriptor


class ToolNotAllowedError(LookupError):
    """
    工具未被授权
    """

    def __init__(self, tool_name: str, agent_type: AgentType | None = None) -> None:
        """
        初始化异常

        参数：
            tool_name: 工具名称
            agent_type: Agent 类型
        """
        super().__init__(f"工具 {tool_name!r} 未被 {agent_type} 授权")
        self.tool_name = tool_name


@dataclass(frozen=True)
class ToolBox:
    """
    只读工具箱
    """

    """按名称索引的工具
    """
    _tools: Mapping[str, ToolDescriptor]

    def names(self) -> tuple[str, ...]:
        """
        工具名称列表

        返回：
            tuple[str, ...]: 工具名称
        """
        return tuple(self._tools)

    def get(self, name: str) -> ToolDescriptor:
        """
        获取工具，未授权时抛错

        参数：
            name: 工具名称

        返回：
            ToolDescriptor: 工具描述符

        异常：
            ToolNotAllowedError: 工具不在工具箱内
        """
        try:
            return self._tools[name]
        except KeyError as exc:
            raise ToolNotAllowedError(name) from exc

    def __contains__(self, name: object) -> bool:
        """
        是否包含工具

        参数：
            name: 工具名称

        返回：
            bool: 是否包含
        """
        return name in self._tools


class ToolRegistry:
    """
    工具注册表
    """

    def __init__(self, descriptors: Iterable[ToolDescriptor]) -> None:
        """
        初始化注册表

        参数：
            descriptors: 工具描述符
        """
        all_tools = tuple(descriptors)
        by_scope: dict[AgentType, dict[str, ToolDescriptor]] = {}
        for descriptor in all_tools:
            for scope in descriptor.scopes:
                by_scope.setdefault(scope, {})[descriptor.name] = descriptor
        self._all = all_tools
        self._by_scope = by_scope

    def all(self) -> tuple[ToolDescriptor, ...]:
        """
        全部工具

        返回：
            tuple[ToolDescriptor, ...]: 工具描述符
        """
        return self._all

    def resolve(self, agent_type: AgentType) -> ToolBox:
        """
        解析某 Agent 的只读工具箱

        参数：
            agent_type: Agent 类型

        返回：
            ToolBox: 只读工具箱
        """
        return ToolBox(MappingProxyType(dict(self._by_scope.get(agent_type, {}))))
