"""
LLM 重试策略
只负责判断"是否重试"与"下次重试前等待多久"，不发送请求、不解析响应。

@Author ByDWL
"""

from app.clients.exceptions import LLMCallError
from app.clients.http_retry import RETRYABLE_HTTP_STATUS, backoff_seconds
from app.models.enums.llm.llm_status import LLMStatus


class LLMRetryPolicy:
    """
    LLM 重试策略
    """

    def __init__(self, retry_times: int) -> None:
        """
        初始化重试策略

        参数：
            retry_times: 配置的重试次数
        """
        self._attempts = max(0, retry_times) + 1

    @property
    def attempts(self) -> int:
        """
        总尝试次数（首次 + 重试）

        返回：
            int: 总尝试次数
        """
        return self._attempts

    @staticmethod
    def is_retryable(exc: LLMCallError) -> bool:
        """
        判断失败是否可重试

        参数：
            exc: 调用异常

        返回：
            bool: 是否可重试
        """
        if exc.status == LLMStatus.TIMEOUT:
            return True
        return exc.status == LLMStatus.HTTP_ERROR and exc.http_status in RETRYABLE_HTTP_STATUS

    @staticmethod
    def backoff_seconds(attempt: int) -> float:
        """
        计算下次重试前的等待秒数

        参数：
            attempt: 从 0 开始的尝试序号

        返回：
            float: 等待秒数
        """
        return backoff_seconds(attempt)
