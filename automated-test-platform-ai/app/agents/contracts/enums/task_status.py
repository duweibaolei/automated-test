"""
子任务状态枚举

@Author ByDWL
"""

from enum import Enum


class TaskStatus(str, Enum):
    """
    子任务状态
    """

    """
    成功
    """
    SUCCESS = "success"

    """
    失败
    """
    FAILED = "failed"

    """
    因缺必填参数跳过
    """
    SKIPPED = "skipped"
