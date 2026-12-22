"""
Embedding 传输重试
只发送单个批次请求并在可重试错误上按配置重试，不解析响应、不编排批次。

@Author ByDWL
"""

import asyncio
from typing import Any

import httpx
from loguru import logger

from app.clients.exceptions import EmbeddingClientError
from app.clients.http_retry import RETRYABLE_HTTP_STATUS, backoff_seconds
from app.core.config import Settings


async def post_batch(
    client: httpx.AsyncClient,
    settings: Settings,
    url: str,
    headers: dict[str, str],
    body: dict[str, Any],
) -> httpx.Response:
    """
    发送单个批次并返回成功响应，可重试错误按配置重试

    参数：
        client: 复用的 HTTP 客户端
        settings: 应用配置
        url: 接口地址
        headers: 请求头
        body: 请求体

    返回：
        httpx.Response: 状态码小于 400 的响应

    异常：
        EmbeddingClientError: 调用失败或重试次数用尽
    """
    attempts = max(settings.EMBEDDING_RETRY_TIMES, 0) + 1
    for attempt in range(attempts):
        try:
            response = await client.post(url, headers=headers, json=body)
        except httpx.TimeoutException as exc:
            error = EmbeddingClientError(f"Embedding 调用超时：{exc}")
        except httpx.HTTPError as exc:
            error = EmbeddingClientError(f"Embedding 调用失败：{exc}")
        else:
            if response.status_code < 400:
                return response
            error = EmbeddingClientError(f"Embedding 返回 HTTP {response.status_code}")
            if response.status_code not in RETRYABLE_HTTP_STATUS:
                raise error
        if attempt + 1 >= attempts:
            raise error
        logger.warning(
            "Embedding 调用失败，准备重试 | attempt={} reason={}",
            attempt + 1,
            error.message,
        )
        await asyncio.sleep(backoff_seconds(attempt))

    raise EmbeddingClientError("Embedding 调用失败")
