"""
服务状态枚举

@Author ByDWL
"""

from enum import Enum


class ServiceStatus(str, Enum):
    """
    服务健康状态
    健康检查返回的稳定取值，供 Java 侧与运维按状态摘除实例。
    """

    """
    全部依赖可用
    """
    UP = "UP"

    """
    部分能力降级，核心流程仍可用
    """
    DEGRADED = "DEGRADED"

    """
    核心能力不可用
    """
    DOWN = "DOWN"
