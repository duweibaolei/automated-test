"""
运行态存储端口

@Author ByDWL
"""

from typing import Protocol

from app.agents.contracts.output.result import AgentRunResult


class RunStorePort(Protocol):
    """
    运行态存储协议
    """

    async def create_if_absent(self, run_id: str) -> bool:
        """
        幂等创建运行记录

        参数：
            run_id: 编排运行 ID

        返回：
            bool: True 表示本次创建成功，False 表示已存在
        """
        ...

    async def complete(self, result: AgentRunResult) -> None:
        """
        写入终态结果

        参数：
            result: 运行结果
        """
        ...

    async def get(self, run_id: str) -> AgentRunResult | None:
        """
        读取运行结果

        参数：
            run_id: 编排运行 ID

        返回：
            AgentRunResult | None: 运行结果，不存在或过期返回 None
        """
        ...
