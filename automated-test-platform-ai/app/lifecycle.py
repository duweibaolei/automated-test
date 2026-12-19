"""
应用生命周期
只负责启动/关闭时的日志与资源钩子。

@Author ByDWL
"""

from collections.abc import AsyncIterator
from contextlib import asynccontextmanager

from fastapi import FastAPI
from loguru import logger

from app.composition import get_embedding_client
from app.core.config import get_settings
from app.core.logging import setup_logging


@asynccontextmanager
async def lifespan(_app: FastAPI) -> AsyncIterator[None]:
    """
    应用生命周期管理

    参数：
        _app: FastAPI 应用实例

    产出：
        None: 应用运行期间
    """
    setup_logging()

    settings = get_settings()
    logger.info(
        "AI 服务启动中 | host={} port={} log_level={} log_format={} llm_enabled={}",
        settings.SERVICE_HOST,
        settings.SERVICE_PORT,
        settings.LOG_LEVEL,
        settings.LOG_FORMAT,
        settings.llm_enabled,
    )
    yield
    await get_embedding_client().aclose()
    logger.info("AI 服务关闭")
