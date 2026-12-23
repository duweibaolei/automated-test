"""
共享 LLM JSON 分析流程
收敛四个能力分析器重复的「调用客户端、提取 JSON、合并字段、校验模型」流程；提示词组装仍由各能力负责。

@Author ByDWL
"""

from collections.abc import Callable
from typing import Any

from loguru import logger
from pydantic import BaseModel, ValidationError

from app.clients.llm import LLMClient
from app.utils.json_extract import extract_json_object, extract_json_value


async def analyze_json[ResultModel: BaseModel](
    client: LLMClient,
    *,
    system_prompt: str,
    user_prompt: str,
    result_model: type[ResultModel],
    extra_fields: dict[str, Any],
    label: str,
    payload_normalizer: Callable[[Any], dict[str, Any] | None] | None = None,
) -> ResultModel | None:
    """
    调用 LLM 并将返回内容解析为指定结果模型

    参数：
        client: LLM HTTP 客户端
        system_prompt: 系统提示词
        user_prompt: 用户提示词
        result_model: 结果模型类型
        extra_fields: 合并到模型输入的业务字段
        label: 日志中的中文能力名
        payload_normalizer: 可选的载荷归一化器，用于兼容模型返回数组或单对象

    返回：
        ResultModel | None: 校验通过的结果，失败返回 None
    """
    raw = await client.generate(user_prompt, system_prompt)
    if raw is None:
        return None

    payload: Any = extract_json_value(raw) if payload_normalizer is not None else extract_json_object(raw)
    if payload is not None and payload_normalizer is not None:
        payload = payload_normalizer(payload)
    if not isinstance(payload, dict) or not payload:
        logger.warning("LLM {}返回内容不是合法 JSON", label)
        return None

    try:
        return result_model.model_validate({**payload, **extra_fields})
    except ValidationError as exc:
        logger.warning("LLM {}结果校验失败：{}", label, exc)
        return None
