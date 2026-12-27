"""
结果来源枚举

@Author ByDWL
"""

from enum import Enum


class ResultSource(str, Enum):
    """
    结果来源
    标识结果由真实 LLM 生成还是由确定性启发式兜底生成，避免 mock 数据被误用。
    """

    """
    真实 LLM
    """
    LLM = "llm"

    """
    启发式兜底
    """
    HEURISTIC = "heuristic"
