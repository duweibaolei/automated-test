"""
LLM 回落执行器
统一处理"优先 LLM、失败回落规则"的策略：是否启用、严格模式是否抛错、
回落时把真实原因与结果来源一次性写入结果。四个 service 共用同一份逻辑。
它是"结果来源"的唯一裁决点：LLM 成功时保持分析器给出的来源，
回落时统一改写为启发式并附带失败原因，避免出现自相矛盾的组合。

@Author ByDWL
"""

from collections.abc import Awaitable, Callable
from typing import TypeVar

from loguru import logger

from app.clients.exceptions import LLMCallError
from app.core.config import Settings
from app.models.common.sourced_result import SourcedResult
from app.models.enums.analysis.result_source import ResultSource
from app.models.enums.llm.llm_status import LLMStatus

T = TypeVar("T", bound=SourcedResult)


class LLMFallbackExecutor:
    """
    LLM 回落执行器
    """

    def __init__(self, settings: Settings) -> None:
        """
        初始化执行器

        参数：
            settings: 应用配置（由装配点注入）
        """
        self._settings = settings

    async def execute(
        self,
        llm_call: Callable[[], Awaitable[T | None]],
        rule_call: Callable[[], T],
        operation: str,
    ) -> T:
        """
        执行"优先 LLM、失败回落规则"

        参数：
            llm_call: LLM 路径调用
            rule_call: 规则路径调用
            operation: 操作标识，用于日志

        返回：
            T: 业务结果

        异常：
            LLMCallError: 严格模式下调用失败
        """
        if not self._settings.llm_enabled:
            logger.debug("LLM 未启用，直接使用规则结果 | operation={}", operation)
            return self._mark(rule_call(), LLMStatus.DISABLED)

        try:
            result = await llm_call()
        except LLMCallError as exc:
            return self._handle_llm_error(operation, exc, rule_call)
        if result is None:
            logger.warning("LLM 输出不可用，回落规则 | operation={}", operation)
            return self._mark(rule_call(), LLMStatus.INVALID_OUTPUT)
        return result

    def _handle_llm_error(
        self,
        operation: str,
        exc: LLMCallError,
        rule_call: Callable[[], T],
    ) -> T:
        """
        处理 LLM 调用失败：严格模式抛出异常，否则回落规则并记录失败原因

        参数：
            operation: 操作标识
            exc: LLM 调用异常
            rule_call: 规则路径调用

        返回：
            T: 回落后的业务结果

        异常：
            LLMCallError: 严格模式下重新抛出
        """
        if self._settings.LLM_STRICT_ENABLED:
            logger.error(
                "LLM 调用失败，严格模式直接报错 | operation={} status={} http_status={} provider_code={}",
                operation,
                exc.status.value,
                exc.http_status,
                exc.provider_code,
            )
            raise exc
        logger.warning(
            "LLM 调用失败，回落规则 | operation={} status={} http_status={} provider_code={}",
            operation,
            exc.status.value,
            exc.http_status,
            exc.provider_code,
        )
        return self._mark(rule_call(), exc.status)

    @staticmethod
    def _mark(result: T, status: LLMStatus) -> T:
        """
        标记回落结果的原因与来源

        参数：
            result: 规则结果
            status: 降级原因

        返回：
            T: 带标记的结果
        """
        return result.model_copy(
            update={"llm_status": status, "source": ResultSource.HEURISTIC},
        )
