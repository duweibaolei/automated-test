"""
LLM 调用状态枚举

@Author ByDWL
"""

from enum import Enum


class LLMStatus(str, Enum):
    """
    LLM 调用状态
    标识一次业务请求最终走的路径：模型成功、未启用、或某类失败后回落规则。
    """

    """
    模型调用成功
    """
    OK = "ok"

    """
    未启用模型
    """
    DISABLED = "disabled"

    """
    调用超时
    """
    TIMEOUT = "timeout"

    """
    HTTP 错误
    """
    HTTP_ERROR = "http_error"

    """
    HTTP 200 但业务码失败
    """
    BUSINESS_ERROR = "business_error"

    """
    响应结构不符合预期
    """
    INVALID_RESPONSE = "invalid_response"

    """
    模型返回内容无法解析为业务结果
    """
    INVALID_OUTPUT = "invalid_output"
