"""
JSON 提取工具
只负责从 LLM 文本中剥离 Markdown 代码围栏并提取 JSON 对象，不做任何业务校验。

@Author ByDWL
"""

import json
from typing import Any, cast


def _strip_code_fence(raw: str) -> str:
    """
    去除 Markdown 代码围栏

    参数：
        raw: 原始文本

    返回：
        str: 去除围栏后的文本
    """
    text = raw.strip()
    if not text.startswith("```"):
        return text

    lines = text.splitlines()
    if lines and lines[0].startswith("```"):
        lines = lines[1:]
    if lines and lines[-1].strip() == "```":
        lines = lines[:-1]
    return "\n".join(lines).strip()


def extract_json_object(raw: str) -> dict[str, Any] | None:
    """
    从文本中提取 JSON 对象

    参数：
        raw: LLM 返回文本

    返回：
        dict[str, Any] | None: 解析结果，失败返回 None
    """
    text = _strip_code_fence(raw)
    start = text.find("{")
    end = text.rfind("}")
    if start < 0 or end <= start:
        return None

    try:
        parsed: object = json.loads(text[start : end + 1])
    except json.JSONDecodeError:
        return None

    if not isinstance(parsed, dict):
        return None
    return cast(dict[str, Any], parsed)
