"""
耗时计算工具测试

@Author ByDWL
"""

from app.utils.timing import elapsed_ms


def test_elapsed_ms_uses_injected_clock() -> None:
    """验证可注入时钟与毫秒取整"""
    current = 10.5
    assert elapsed_ms(10.25, clock=lambda: current) == 250
