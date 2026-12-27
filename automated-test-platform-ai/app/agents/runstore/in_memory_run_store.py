"""
进程内运行态存储
以 runId 为幂等键创建记录，完成后写入终态结果；带 TTL 与 asyncio 锁；要求单 worker、单副本部署。

@Author ByDWL
"""

import asyncio
import time
from collections.abc import Callable
from dataclasses import dataclass

from app.agents.contracts.enums.run_status import RunStatus
from app.agents.contracts.output.result import AgentRunResult


@dataclass
class _Entry:
    """
    运行条目
    """

    expires_at: float
    result: AgentRunResult


class InMemoryRunStore:
    """
    进程内运行态存储
    """

    def __init__(
        self,
        ttl_seconds: int = 3600,
        clock: Callable[[], float] = time.monotonic,
    ) -> None:
        """
        初始化存储

        参数：
            ttl_seconds: 过期时间(秒)
            clock: 时钟（可注入）
        """
        self._ttl_seconds = ttl_seconds
        self._clock = clock
        self._entries: dict[str, _Entry] = {}
        self._lock = asyncio.Lock()

    async def create_if_absent(self, run_id: str) -> bool:
        """
        幂等创建运行记录

        参数：
            run_id: 编排运行 ID

        返回：
            bool: True 表示创建成功，False 表示已存在有效记录
        """
        async with self._lock:
            entry = self._entries.get(run_id)
            if entry is not None and self._clock() < entry.expires_at:
                return False
            self._entries[run_id] = _Entry(
                expires_at=self._clock() + self._ttl_seconds,
                result=AgentRunResult(run_id=run_id, status=RunStatus.RUNNING),
            )
            return True

    async def complete(self, result: AgentRunResult) -> None:
        """
        写入终态结果

        参数：
            result: 运行结果
        """
        async with self._lock:
            self._entries[result.run_id] = _Entry(
                expires_at=self._clock() + self._ttl_seconds,
                result=result,
            )

    async def get(self, run_id: str) -> AgentRunResult | None:
        """
        读取运行结果

        参数：
            run_id: 编排运行 ID

        返回：
            AgentRunResult | None: 结果深拷贝，不存在或过期返回 None
        """
        async with self._lock:
            entry = self._entries.get(run_id)
            if entry is None:
                return None
            if self._clock() >= entry.expires_at:
                del self._entries[run_id]
                return None
            return entry.result.model_copy(deep=True)
