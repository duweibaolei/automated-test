"""
耗时计算工具

@Author ByDWL
"""

import time
from collections.abc import Callable


def elapsed_ms(started: float, clock: Callable[[], float] = time.perf_counter) -> int:
    """
    计算起始时间到当前时刻的毫秒耗时

    参数：
        started: 起始时钟值
        clock: 可注入时钟，默认使用单调高精度时钟

    返回：
        int: 向下取整的毫秒耗时
    """
    return int((clock() - started) * 1000)
