"""
LLM HTTP 客户端
只负责一次对话补全的传输编排：按依赖注入的请求构造器发起请求，
按依赖注入的重试策略决定是否重试，按依赖注入的响应解析器取得文本。
配置、请求构造、重试策略与供应商错误判定均不在本文件内实现。

@Author ByDWL
"""

import asyncio

import httpx
from loguru import logger

from app.clients.exceptions import LLMCallError
from app.clients.llm.request import LLMRequest, LLMRequestBuilder
from app.clients.llm.response import LLMResponseParser
from app.clients.llm.retry import LLMRetryPolicy
from app.core.config import Settings
from app.core.dependency_state import LLM_DEPENDENCY, DependencyState
from app.models.enums.llm.llm_status import LLMStatus


class LLMClient:
    """
    LLM HTTP 客户端
    """

    def __init__(
        self,
        settings: Settings,
        request_builder: LLMRequestBuilder,
        response_parser: LLMResponseParser,
        retry_policy: LLMRetryPolicy,
        state: DependencyState | None = None,
    ) -> None:
        """
        初始化客户端

        参数：
            settings: 应用配置（由装配点注入）
            request_builder: 请求构造器
            response_parser: 响应解析器
            retry_policy: 重试策略
            state: 依赖最近调用状态，用于健康检查
        """
        self._settings = settings
        self._request_builder = request_builder
        self._response_parser = response_parser
        self._retry_policy = retry_policy
        self._state = state

    async def generate(self, prompt: str, system_prompt: str | None = None) -> str | None:
        """
        调用 LLM 生成文本

        参数：
            prompt: 用户提示词
            system_prompt: 系统提示词(可选)

        返回：
            str | None: 生成文本；未启用返回 None

        异常：
            LLMCallError: 调用失败
        """
        if not self._settings.llm_enabled:
            logger.debug("LLM 未启用，使用启发式兜底")
            return None

        request = self._request_builder.build(prompt, system_prompt)
        try:
            text = await self._send_with_retry(request)
        except LLMCallError as exc:
            if self._state is not None:
                self._state.record_failure(LLM_DEPENDENCY, exc.message)
            raise
        if self._state is not None:
            self._state.record_success(LLM_DEPENDENCY)
        return text

    async def _send_with_retry(self, request: LLMRequest) -> str:
        """
        按重试策略发送请求

        参数：
            request: 请求描述

        返回：
            str: 生成文本

        异常：
            LLMCallError: 调用失败
        """
        attempts = self._retry_policy.attempts

        for attempt in range(attempts):
            try:
                return await self._send(request)
            except LLMCallError as exc:
                if attempt == attempts - 1 or not self._retry_policy.is_retryable(exc):
                    raise
                logger.warning(
                    "LLM 调用失败，准备重试 | attempt={} status={} http_status={}",
                    attempt + 1,
                    exc.status.value,
                    exc.http_status,
                )
                await asyncio.sleep(self._retry_policy.backoff_seconds(attempt))

        return ""

    async def _send(self, request: LLMRequest) -> str:
        """
        执行单次请求并解析结果

        参数：
            request: 请求描述

        返回：
            str: 生成文本

        异常：
            LLMCallError: 调用失败
        """
        try:
            async with httpx.AsyncClient(
                timeout=httpx.Timeout(self._settings.LLM_TIMEOUT),
                verify=self._settings.LLM_VERIFY_SSL,
            ) as client:
                response = await client.post(request.url, headers=request.headers, json=request.body)
        except httpx.TimeoutException as exc:
            raise LLMCallError(
                LLMStatus.TIMEOUT,
                f"LLM 调用超时：{exc}",
            ) from exc
        except httpx.HTTPError as exc:
            raise LLMCallError(
                LLMStatus.HTTP_ERROR,
                f"LLM 调用失败：{exc}",
            ) from exc

        if response.status_code >= 400:
            raise LLMCallError(
                LLMStatus.HTTP_ERROR,
                f"LLM 返回 HTTP {response.status_code}",
                http_status=response.status_code,
            )

        return self._response_parser.parse(response.text, response.status_code)
