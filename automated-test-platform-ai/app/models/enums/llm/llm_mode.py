"""
LLM 模式枚举

@Author ByDWL
"""

from enum import Enum


class LLMMode(str, Enum):
    """
    LLM 模式
    健康检查返回的运行模式，供 Java 侧按稳定取值判断。
    """

    """
    已启用真实模型
    """
    LLM = "llm"

    """
    未启用模型，走本地模拟
    """
    MOCK = "mock"
