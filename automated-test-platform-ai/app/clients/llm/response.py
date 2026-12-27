"""
LLM 响应解析器
只负责解释供应商返回的响应体：JSON 解码、业务错误识别、提取 choices[0].message.content。
不发送请求、不决定是否重试、不构造业务模型。

@Author ByDWL
"""

import json
from typing import Any

from app.clients.exceptions import LLMCallError
from app.models.enums.llm.llm_status import LLMStatus

"""
业务成功码
"""
_SUCCESS_CODES = frozenset({"0", "200"})


class LLMResponseParser:
    """
    LLM 响应解析器
    """

    def parse(self, text: str, http_status: int) -> str:
        """
        解析响应体并返回生成文本

        参数：
            text: 响应原始文本
            http_status: HTTP 状态码

        返回：
            str: 生成文本

        异常：
            LLMCallError: 响应不可用
        """
        payload = self._decode(text, http_status)
        self._raise_on_business_error(payload, http_status)

        if self._extract_finish_reason(payload) == "length":
            raise LLMCallError(
                LLMStatus.INVALID_OUTPUT,
                "LLM 输出达到 max_tokens 上限被截断，请提高 LLM_MAX_TOKENS 或更换模型",
                http_status=http_status,
            )

        content = self._extract_content(payload)
        if content is None:
            raise LLMCallError(
                LLMStatus.INVALID_RESPONSE,
                "LLM 响应缺少 choices[0].message.content",
                http_status=http_status,
            )
        if not content.strip():
            raise LLMCallError(
                LLMStatus.INVALID_OUTPUT,
                "LLM 返回内容为空",
                http_status=http_status,
            )
        return content

    @staticmethod
    def _decode(text: str, http_status: int) -> Any:
        """
        解码响应 JSON

        参数：
            text: 响应原始文本
            http_status: HTTP 状态码

        返回：
            Any: 解码后的 JSON

        异常：
            LLMCallError: 响应不是合法 JSON
        """
        try:
            return json.loads(text)
        except ValueError as exc:
            raise LLMCallError(
                LLMStatus.INVALID_RESPONSE,
                "LLM 响应不是合法 JSON",
                http_status=http_status,
            ) from exc

    @staticmethod
    def _raise_on_business_error(payload: Any, http_status: int) -> None:
        """
        识别 HTTP 200 但业务失败的响应

        参数：
            payload: 响应 JSON
            http_status: HTTP 状态码

        异常：
            LLMCallError: 业务错误
        """
        if not isinstance(payload, dict):
            raise LLMCallError(
                LLMStatus.INVALID_RESPONSE,
                "LLM 响应结构不是 JSON 对象",
                http_status=http_status,
            )

        if payload.get("error"):
            raise LLMCallError(
                LLMStatus.BUSINESS_ERROR,
                "LLM 返回业务错误",
                http_status=http_status,
                provider_code=str(payload.get("code") or ""),
            )

        code = payload.get("code")
        if code is not None and str(code).strip() not in _SUCCESS_CODES:
            raise LLMCallError(
                LLMStatus.BUSINESS_ERROR,
                f"LLM 返回业务错误码 {code}",
                http_status=http_status,
                provider_code=str(code),
            )

        if payload.get("success") is False:
            raise LLMCallError(
                LLMStatus.BUSINESS_ERROR,
                "LLM 返回 success=false",
                http_status=http_status,
                provider_code=str(payload.get("code") or ""),
            )

    @staticmethod
    def _extract_finish_reason(payload: Any) -> str | None:
        """
        提取首个候选的结束原因

        参数：
            payload: 响应 JSON

        返回：
            str | None: 结束原因，缺失或非字符串返回 None
        """
        if not isinstance(payload, dict):
            return None

        choices = payload.get("choices")
        if not isinstance(choices, list) or not choices:
            return None

        first = choices[0]
        if not isinstance(first, dict):
            return None

        finish_reason = first.get("finish_reason")
        if not isinstance(finish_reason, str):
            return None
        return finish_reason

    @staticmethod
    def _extract_content(payload: Any) -> str | None:
        """
        从 OpenAI 兼容响应中提取内容

        参数：
            payload: 响应 JSON

        返回：
            str | None: 消息内容
        """
        if not isinstance(payload, dict):
            return None

        choices = payload.get("choices")
        if not isinstance(choices, list) or not choices:
            return None

        first = choices[0]
        if not isinstance(first, dict):
            return None

        message = first.get("message")
        if not isinstance(message, dict):
            return None

        content = message.get("content")
        if not isinstance(content, str):
            return None
        return content
