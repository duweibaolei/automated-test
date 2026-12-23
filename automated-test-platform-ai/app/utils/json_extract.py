"""
JSON 提取工具
只负责从 LLM 文本中剔除 think 块并按位置解析首个 JSON 对象，不做任何业务校验。

@Author ByDWL
"""

import json
import re
from typing import Any, cast

"""
think 块匹配规则
"""
_THINK_BLOCK_PATTERN = re.compile(r"<think>.*?</think>", re.DOTALL)


def extract_json_value(raw: str) -> dict[str, Any] | list[Any] | None:
    """
    从文本中提取首个合法 JSON 对象或数组

    参数：
        raw: LLM 返回文本

    返回：
        dict[str, Any] | list[Any] | None: 解析结果，失败返回 None
    """
    text = _THINK_BLOCK_PATTERN.sub("", raw)
    decoder = json.JSONDecoder()
    for index, char in enumerate(text):
        if char not in "{[":
            continue
        try:
            parsed, _ = decoder.raw_decode(text, index)
        except json.JSONDecodeError:
            continue
        if isinstance(parsed, (dict, list)):
            return cast(dict[str, Any] | list[Any], parsed)
    return None


def extract_json_object(raw: str) -> dict[str, Any] | None:
    """
    从文本中提取首个合法 JSON 对象

    参数：
        raw: LLM 返回文本

    返回：
        dict[str, Any] | None: 解析结果，失败返回 None
    """
    text = _THINK_BLOCK_PATTERN.sub("", raw)
    decoder = json.JSONDecoder()
    for index, char in enumerate(text):
        if char != "{":
            continue
        try:
            parsed, _ = decoder.raw_decode(text, index)
        except json.JSONDecodeError:
            continue
        if isinstance(parsed, dict):
            return cast(dict[str, Any], parsed)
    return None
