"""
外部客户端异常
LLM 部分把"未启用"与"调用失败"区分开：未启用由客户端返回 None，调用失败一律抛出本异常；
Embedding 部分统一抛出向量化异常，供业务域翻译为领域异常。

@Author ByDWL
"""

from app.models.enums.llm.llm_status import LLMStatus
from app.vector.errors import VectorEmbeddingError


class LLMCallError(Exception):
    """
    LLM 调用失败
    """

    def __init__(
        self,
        status: LLMStatus,
        message: str,
        *,
        http_status: int | None = None,
        provider_code: str | None = None,
    ) -> None:
        """
        初始化异常

        参数：
            status: 失败类型
            message: 错误描述
            http_status: HTTP 状态码
            provider_code: 业务错误码
        """
        super().__init__(message)
        self.status = status
        self.message = message
        self.http_status = http_status
        self.provider_code = provider_code


class EmbeddingClientError(VectorEmbeddingError):
    """
    Embedding 调用失败或配置缺失
    """
