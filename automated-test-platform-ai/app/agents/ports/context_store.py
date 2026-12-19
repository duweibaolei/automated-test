"""
短期上下文存储端口

@Author ByDWL
"""

from typing import Protocol

from app.agents.contracts.context import AgentContext, ContextUpdate


class ShortTermContextStorePort(Protocol):
    """
    短期上下文存储协议
    """

    async def load(self, session_id: str) -> AgentContext:
        """
        加载会话上下文

        参数：
            session_id: 会话 ID

        返回：
            AgentContext: 上下文快照
        """
        ...

    async def save(self, update: ContextUpdate) -> None:
        """
        写回上下文

        参数：
            update: 上下文写回
        """
        ...
