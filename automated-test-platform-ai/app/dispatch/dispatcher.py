"""
动作调度器
统一完成动作查找、入参校验、处理器调用与耗时日志，是全部业务动作的唯一调度入口。

@Author ByDWL
"""

import time
from collections.abc import Callable, Mapping
from typing import Any

from loguru import logger
from pydantic import BaseModel, ValidationError

from app.dispatch.contracts import ActionCatalog, ActionDescriptor, ActionName
from app.dispatch.errors import ActionPayloadError
from app.dispatch.registry import ActionRegistry
from app.utils.timing import elapsed_ms


class ActionDispatcher:
    """
    动作调度器
    """

    def __init__(self, registry: ActionRegistry, clock: Callable[[], float] = time.perf_counter) -> None:
        """
        初始化调度器

        参数：
            registry: 动作注册表
            clock: 可注入时钟，用于计算调度耗时
        """
        self._registry = registry
        self._clock = clock

    async def dispatch(
        self,
        action: ActionName | str,
        payload: Mapping[str, Any] | None = None,
    ) -> BaseModel:
        """
        按动作名与载荷调度动作

        参数：
            action: 动作名称
            payload: 动作入参载荷

        返回：
            BaseModel: 动作结果模型

        异常：
            UnknownActionError: 动作名称非法或未注册
            ActionPayloadError: 入参校验失败
        """
        descriptor = self._registry.get(action)
        try:
            request = descriptor.request_model.model_validate(dict(payload or {}))
        except ValidationError as exc:
            raise ActionPayloadError(descriptor.action.value, exc.errors()) from exc
        return await self._invoke(descriptor, request)

    async def dispatch_model(self, action: ActionName | str, request: BaseModel) -> BaseModel:
        """
        调度已由调用方完成模型校验的动作

        参数：
            action: 动作名称
            request: 已校验的请求模型

        返回：
            BaseModel: 动作结果模型

        异常：
            UnknownActionError: 动作名称非法或未注册
        """
        descriptor = self._registry.get(action)
        return await self._invoke(descriptor, request)

    async def catalog(self) -> ActionCatalog:
        """
        获取动作目录

        返回：
            ActionCatalog: 动作目录
        """
        return self._registry.catalog()

    async def _invoke(self, descriptor: ActionDescriptor, request: BaseModel) -> BaseModel:
        """
        执行动作处理器并记录耗时

        参数：
            descriptor: 动作描述符
            request: 已校验的请求模型

        返回：
            BaseModel: 动作结果模型
        """
        started = self._clock()
        result = await descriptor.handler(request)
        logger.debug(
            "动作调度完成 | action={} elapsed_ms={}",
            descriptor.action.value,
            elapsed_ms(started, self._clock),
        )
        return result
