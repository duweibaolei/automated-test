"""
LLM 配置加载
从本地未跟踪 JSON 文件加载结构化配置目录，文件缺失时由调用方回落。

@Author ByDWL
"""

import json
from pathlib import Path

from pydantic import ValidationError

from .models import LlmCatalog


def load_catalog(path: str | Path | None) -> LlmCatalog | None:
    """
    加载本地结构化配置
    文件不存在时返回 None，由调用方回落到旧版单密钥环境变量。

    参数：
        path: 配置路径

    返回：
        LlmCatalog | None: 配置目录，缺失时为 None

    异常：
        RuntimeError: 文件无法读取、JSON 非法或结构校验失败
    """
    if path is None or not str(path).strip():
        return None

    config_path = Path(path)
    if not config_path.is_file():
        return None

    try:
        raw = json.loads(config_path.read_text(encoding="utf-8"))
    except json.JSONDecodeError as exc:
        raise RuntimeError(f"LLM 配置 JSON 解析失败：{config_path} 第 {exc.lineno} 行") from None
    except OSError as exc:
        raise RuntimeError(f"LLM 配置读取失败：{config_path}") from exc

    try:
        return LlmCatalog.model_validate(raw)
    except ValidationError as exc:
        details = "; ".join(
            f"{'.'.join(str(part) for part in error['loc'])}: {error['msg']}"
            for error in exc.errors(include_input=False, include_url=False)
        )
        raise RuntimeError(f"LLM 配置校验失败：{config_path}：{details}") from None
