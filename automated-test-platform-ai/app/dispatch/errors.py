"""
统一动作调度异常
未找到动作、入参校验失败与资源不存在均转换为统一异常，由接口层映射为 R 结构。

@Author ByDWL
"""

from collections.abc import Mapping, Sequence
from typing import Any

from app.core.constants.api.response import INVALID_REQUEST_MESSAGE


class DispatchError(Exception):
    """
    动作调度异常基类
    """

    def __init__(self, message: str) -> None:
        """
        初始化异常

        参数：
            message: 中文错误信息
        """
        super().__init__(message)
        self.message = message


class UnknownActionError(DispatchError):
    """
    动作未注册或名称非法
    """

    def __init__(self, action: str) -> None:
        """
        初始化异常

        参数：
            action: 请求的动作名称
        """
        super().__init__(f"未找到动作：{action}")


class ActionPayloadError(DispatchError):
    """
    动作入参校验失败
    """

    def __init__(self, action: str, errors: Sequence[Mapping[str, Any]] | None = None) -> None:
        """
        初始化异常

        参数：
            action: 动作名称
            errors: Pydantic 校验错误列表
        """
        self.action = action
        self.errors: list[dict[str, Any]] = [dict(item) for item in errors or ()]
        super().__init__(format_validation_message(self.errors))


class ActionResourceNotFoundError(DispatchError):
    """
    动作处理的资源不存在
    """


def format_validation_message(errors: Sequence[Mapping[str, Any]]) -> str:
    """
    格式化校验错误为统一提示
    取第一条错误并附带字段路径与原因，去除 FastAPI 请求体定位前缀 body。

    参数：
        errors: Pydantic 校验错误列表

    返回：
        str: 中文校验失败提示
    """
    first: Mapping[str, Any] = errors[0] if errors else {}
    location = ".".join(str(part) for part in first.get("loc", ()) if part != "body")
    detail = first.get("msg", "")
    return f"{INVALID_REQUEST_MESSAGE}: {location} {detail}".strip()
