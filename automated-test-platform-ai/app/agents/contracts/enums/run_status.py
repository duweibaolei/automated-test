"""
运行状态枚举

@Author ByDWL
"""

from enum import Enum


class RunStatus(str, Enum):
    """
    一次 Agent 运行的状态
    只有全部任务成功才算成功；成功与失败并存为部分成功；全部失败或无可执行任务为失败。
    """

    """运行中
    """
    RUNNING = "running"

    """全部成功
    """
    SUCCESS = "success"

    """部分成功
    """
    PARTIAL = "partial"

    """失败
    """
    FAILED = "failed"
