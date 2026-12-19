"""
HTTP 重试公共口径
统一可重试状态码与退避秒数，LLM 与 Embedding 客户端共用，避免两处各写一份。

@Author ByDWL
"""

"""
可重试的 HTTP 状态码
"""
RETRYABLE_HTTP_STATUS = frozenset({429, 500, 502, 503, 504})

"""
重试基础退避秒数
"""
RETRY_BACKOFF_SECONDS = 0.5


def backoff_seconds(attempt: int) -> float:
    """
    计算下次重试前的等待秒数

    参数：
        attempt: 从 0 开始的尝试序号

    返回：
        float: 等待秒数
    """
    return RETRY_BACKOFF_SECONDS * (attempt + 1)
