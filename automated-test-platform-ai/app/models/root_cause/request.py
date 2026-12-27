"""
根因分析请求模型

@Author ByDWL
"""

from pydantic import Field

from app.core.constants.api.limits import (
    MAX_CASE_NAME_CHARS,
    MAX_ERROR_MESSAGE_CHARS,
    MAX_EXECUTION_LOG_CHARS,
)
from app.models.common.base import CamelModel


class RootCauseRequest(CamelModel):
    """
    根因分析请求
    """

    """
    用例名称
    """
    case_name: str = Field(
        ...,
        min_length=1,
        max_length=MAX_CASE_NAME_CHARS,
        description="用例名称",
        examples=["用户登录验证"],
    )

    """
    错误信息
    """
    error_message: str = Field(
        ...,
        max_length=MAX_ERROR_MESSAGE_CHARS,
        description="错误信息",
    )

    """
    执行日志
    """
    execution_log: str = Field(
        default="",
        max_length=MAX_EXECUTION_LOG_CHARS,
        description="执行日志",
    )
