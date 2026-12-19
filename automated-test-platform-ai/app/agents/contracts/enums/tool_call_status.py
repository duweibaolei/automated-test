"""
工具调用状态枚举

@Author ByDWL
"""

from enum import Enum


class ToolCallStatus(str, Enum):
    """
    工具调用状态
    取值与 Java 侧 ToolCallStatus 对齐。
    """

    """成功
    """
    SUCCESS = "success"

    """失败
    """
    FAILED = "failed"

    """超时
    """
    TIMEOUT = "timeout"
