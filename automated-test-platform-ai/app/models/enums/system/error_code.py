"""
AI 服务错误码

@Author ByDWL
"""

from enum import IntEnum


class ErrorCode(IntEnum):
    """
    AI 服务错误码
    与 Java 端 ErrorCode 5xxx 范围对齐。
    """

    """
    C计算引擎不可用（跨服务码表占位，本服务不产生）
    """
    ENGINE_UNAVAILABLE = 5001

    """
    AI服务不可用（跨服务码表占位，本服务不产生）
    """
    AI_UNAVAILABLE = 5002

    """
    LLM 调用超时
    """
    LLM_TIMEOUT = 5003

    """
    LLM 调用失败
    """
    LLM_CALL_FAILED = 5004

    """
    风险评估参数错误
    """
    RISK_ASSESSMENT_ERROR = 5101

    """
    变更摘要生成失败
    """
    SUMMARY_GENERATION_ERROR = 5102

    """
    根因分析失败
    """
    ROOT_CAUSE_ERROR = 5103

    """
    用例生成失败
    """
    CASE_GENERATION_ERROR = 5104

    """
    知识库向量化失败
    """
    KNOWLEDGE_EMBEDDING_ERROR = 7101

    """
    知识库检索参数非法
    """
    KNOWLEDGE_SEARCH_ERROR = 7102
