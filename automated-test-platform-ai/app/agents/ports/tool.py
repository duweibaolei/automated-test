"""
工具端口

@Author ByDWL
"""

from collections.abc import Mapping
from typing import Any, Protocol


class ToolPort(Protocol):
    """
    工具协议
    """

    """工具名称
    """
    name: str

    async def execute(self, payload: Mapping[str, Any]) -> Any:
        """
        执行工具

        参数：
            payload: 工具入参

        返回：
            Any: 工具输出
        """
        ...
