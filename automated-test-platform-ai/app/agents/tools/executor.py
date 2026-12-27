"""
工具执行器
统一计时、输入输出哈希与状态留痕；工具失败不打断编排，只记录失败。

@Author ByDWL
"""

import asyncio
import json
import time
from collections.abc import Callable, Mapping
from dataclasses import dataclass
from typing import Any

from pydantic import BaseModel

from app.agents.contracts.enums.agent_type import AgentType
from app.agents.contracts.enums.tool_call_status import ToolCallStatus
from app.agents.contracts.memory import ToolCallRecord
from app.agents.tools.registry import ToolBox, ToolNotAllowedError
from app.core.digest import sha256_text


@dataclass(frozen=True)
class ToolCallResult:
    """
    工具调用结果
    """

    """调用留痕
    """
    record: ToolCallRecord

    """工具输出
    """
    value: Any = None


class ToolExecutor:
    """
    工具执行器
    """

    def __init__(
        self,
        run_id: str = "",
        session_id: str = "",
        clock: Callable[[], float] = time.perf_counter,
    ) -> None:
        """
        初始化执行器

        参数：
            run_id: 编排运行 ID
            session_id: 会话 ID
            clock: 时钟（可注入）
        """
        self._run_id = run_id
        self._session_id = session_id
        self._clock = clock

    async def execute(
        self,
        *,
        agent_type: AgentType,
        box: ToolBox,
        tool_name: str,
        payload: Mapping[str, Any],
    ) -> ToolCallResult:
        """
        执行工具

        参数：
            agent_type: Agent 类型
            box: 只读工具箱
            tool_name: 工具名称
            payload: 工具入参

        返回：
            ToolCallResult: 调用结果与留痕

        异常：
            ToolNotAllowedError: 工具不在工具箱内
        """
        descriptor = box.get(tool_name)
        input_hash = _digest(dict(payload))
        started = self._clock()
        try:
            if descriptor.handler is None:
                raise ToolNotAllowedError(tool_name, agent_type)
            value = await asyncio.wait_for(descriptor.handler(payload), timeout=descriptor.timeout_seconds)
        except TimeoutError:
            return self._failure_result(
                agent_type, tool_name, input_hash, started, ToolCallStatus.TIMEOUT, "工具调用超时"
            )
        except Exception as exc:
            return self._failure_result(
                agent_type, tool_name, input_hash, started, ToolCallStatus.FAILED, str(exc)
            )
        return ToolCallResult(
            record=self._record(
                agent_type,
                tool_name,
                input_hash,
                _digest(value),
                started,
                ToolCallStatus.SUCCESS,
                None,
            ),
            value=value,
        )

    def _failure_result(
        self,
        agent_type: AgentType,
        tool_name: str,
        input_hash: str,
        started: float,
        status: ToolCallStatus,
        error_message: str,
    ) -> ToolCallResult:
        """
        构造工具调用失败结果

        参数：
            agent_type: Agent 类型
            tool_name: 工具名称
            input_hash: 输入哈希
            started: 起始时间
            status: 失败状态
            error_message: 错误信息

        返回：
            ToolCallResult: 失败结果与留痕
        """
        return ToolCallResult(
            record=self._record(
                agent_type,
                tool_name,
                input_hash,
                "",
                started,
                status,
                error_message,
            )
        )

    def _record(
        self,
        agent_type: AgentType,
        tool_name: str,
        input_hash: str,
        output_hash: str,
        started: float,
        status: ToolCallStatus,
        error_message: str | None,
    ) -> ToolCallRecord:
        """
        构造调用留痕

        参数：
            agent_type: Agent 类型
            tool_name: 工具名称
            input_hash: 输入哈希
            output_hash: 输出哈希
            started: 起始时间
            status: 调用状态
            error_message: 错误信息

        返回：
            ToolCallRecord: 调用留痕
        """
        return ToolCallRecord(
            run_id=self._run_id,
            session_id=self._session_id,
            agent_type=agent_type,
            tool_name=tool_name,
            input_hash=input_hash,
            output_hash=output_hash,
            latency_ms=int((self._clock() - started) * 1000),
            status=status,
            error_message=error_message,
        )


def _digest(value: Any) -> str:
    """
    规范化后计算 SHA-256

    参数：
        value: 待哈希对象

    返回：
        str: 十六进制摘要
    """
    normalized: Any = value.model_dump(by_alias=True, mode="json") if isinstance(value, BaseModel) else value
    raw = json.dumps(normalized, sort_keys=True, ensure_ascii=False, default=str)
    return sha256_text(raw)
