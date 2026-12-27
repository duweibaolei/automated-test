"""
统一响应体
与 Java 端 R&lt;T&gt; 对齐的统一响应格式，包含 code、message、data、timestamp。

@Author ByDWL
"""

import time
from typing import Generic, TypeVar

from pydantic import BaseModel, Field

from app.core.constants.api.response import DEFAULT_ERROR_MESSAGE, DEFAULT_SUCCESS_MESSAGE, ResponseCode

T = TypeVar("T")


class R(BaseModel, Generic[T]):
    """
    统一响应体
    """

    """
    响应状态码
    """
    code: int = Field(
        default=int(ResponseCode.SUCCESS),
        description="响应状态码",
        examples=[int(ResponseCode.SUCCESS)],
    )

    """
    响应消息
    """
    message: str = Field(
        default=DEFAULT_SUCCESS_MESSAGE,
        description="响应消息",
        examples=[DEFAULT_SUCCESS_MESSAGE],
    )

    """
    响应数据
    """
    data: T | None = Field(default=None, description="响应数据")

    """
    响应时间戳(毫秒)
    """
    timestamp: int = Field(
        default_factory=lambda: int(time.time() * 1000),
        description="响应时间戳(毫秒)",
        examples=[1719936000000],
    )

    @classmethod
    def success(cls, data: T | None = None) -> "R[T]":
        """
        成功响应

        参数：
            data: 响应数据

        返回：
            R[T]: 成功响应体
        """
        return cls(code=int(ResponseCode.SUCCESS), message=DEFAULT_SUCCESS_MESSAGE, data=data)

    @classmethod
    def error(cls, message: str = DEFAULT_ERROR_MESSAGE) -> "R[T]":
        """
        错误响应

        参数：
            message: 错误消息

        返回：
            R[T]: 错误响应体
        """
        return cls(code=int(ResponseCode.INTERNAL_ERROR), message=message, data=None)

    @classmethod
    def error_with_code(cls, code: int, message: str) -> "R[T]":
        """
        带错误码的错误响应

        参数：
            code: 错误码
            message: 错误消息

        返回：
            R[T]: 错误响应体
        """
        return cls(code=code, message=message, data=None)
