"""
进程内短期上下文存储
按 sessionId 保存最近 N 轮与上次已解析入参，带 TTL 与 asyncio 锁；
时钟可注入，便于测试 TTL 与裁剪。
部署约束：单 worker、单副本。

@Author ByDWL
"""

import asyncio
import time
from collections.abc import Callable
from dataclasses import dataclass

from app.agents.contracts.context import AgentContext, ContextTurn, ContextUpdate


@dataclass
class _Entry:
    """
    上下文条目
    """

    expires_at: float
    context: AgentContext


class InMemoryContextStore:
    """
    进程内短期上下文存储
    """

    def __init__(
        self,
        max_turns: int = 20,
        ttl_seconds: int = 1800,
        clock: Callable[[], float] = time.monotonic,
    ) -> None:
        """
        初始化存储

        参数：
            max_turns: 最多保留轮次
            ttl_seconds: 过期时间(秒)
            clock: 时钟（可注入）
        """
        self._max_turns = max_turns
        self._ttl_seconds = ttl_seconds
        self._clock = clock
        self._entries: dict[str, _Entry] = {}
        self._lock = asyncio.Lock()

    async def load(self, session_id: str) -> AgentContext:
        """
        加载会话上下文

        参数：
            session_id: 会话 ID

        返回：
            AgentContext: 上下文快照（深拷贝）
        """
        if not session_id:
            return AgentContext(session_id="")
        async with self._lock:
            return self._current_locked(session_id).model_copy(deep=True)

    async def save(self, update: ContextUpdate) -> None:
        """
        写回上下文

        参数：
            update: 上下文写回
        """
        if not update.session_id:
            return
        async with self._lock:
            current = self._current_locked(update.session_id)
            turns = list(current.turns)
            if update.user_text.strip():
                turns.append(ContextTurn(role="user", content=update.user_text))
            if update.agent_summary.strip():
                turns.append(ContextTurn(role="agent", content=update.agent_summary, agent_type="master"))
            merged_inputs = {**current.last_inputs, **update.resolved_inputs}
            last_intents = list(update.resolved_intents) or list(current.last_intents)
            context = AgentContext(
                session_id=update.session_id,
                turns=turns[-self._max_turns :],
                last_inputs=merged_inputs,
                last_intents=last_intents,
            )
            self._entries[update.session_id] = _Entry(
                expires_at=self._clock() + self._ttl_seconds,
                context=context,
            )

    def _current_locked(self, session_id: str) -> AgentContext:
        """
        读取有效上下文（调用方需持锁）

        参数：
            session_id: 会话 ID

        返回：
            AgentContext: 有效上下文，过期或不存在时返回空上下文
        """
        entry = self._entries.get(session_id)
        if entry is None or self._clock() >= entry.expires_at:
            self._entries.pop(session_id, None)
            return AgentContext(session_id=session_id)
        return entry.context
