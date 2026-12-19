"""
AI 服务日志配置
基于 loguru 的日志配置。开发环境使用可读格式，生产环境使用 JSON 格式。

@Author ByDWL
"""

import json
import sys
from typing import Any

from loguru import logger

from app.core.config import get_settings

SERVICE_NAME = "automated-test-platform-ai"


def _json_sink(message: Any) -> None:
    """
    JSON 格式日志输出
    将 loguru 的日志记录序列化为 JSON 输出到 stderr，便于日志采集系统解析。

    参数：
        message: loguru 日志记录对象
    """
    record = message.record
    log_entry: dict[str, Any] = {
        "timestamp": record["time"].isoformat(),
        "level": record["level"].name,
        "name": record["name"],
        "message": record["message"],
        "service": SERVICE_NAME,
    }
    if record["exception"]:
        exc_type, exc_value, _ = record["exception"]
        log_entry["exception_type"] = str(exc_type) if exc_type else None
        log_entry["exception_message"] = str(exc_value) if exc_value else None

    extra = record.get("extra")
    if extra:
        log_entry["context"] = extra

    sys.stderr.write(json.dumps(log_entry, ensure_ascii=False, default=str) + "\n")
    sys.stderr.flush()


def setup_logging() -> None:
    """
    配置 loguru 日志
    根据 LOG_FORMAT 切换日志格式：json=结构化日志，其他=彩色可读格式。
    """
    settings = get_settings()

    logger.remove()

    log_format = settings.LOG_FORMAT.upper()

    if log_format == "JSON":
        logger.add(
            _json_sink,
            level=settings.LOG_LEVEL.upper(),
        )
    else:
        logger.add(
            sys.stderr,
            level=settings.LOG_LEVEL.upper(),
            format=(
                "<green>{time:YYYY-MM-DD HH:mm:ss.SSS}</green> | "
                "<level>{level: <8}</level> | "
                "<cyan>{name}</cyan>:<cyan>{function}</cyan>:<cyan>{line}</cyan> | "
                "<level>{message}</level>"
            ),
            colorize=True,
        )
