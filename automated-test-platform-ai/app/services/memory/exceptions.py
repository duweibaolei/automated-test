"""
记忆服务异常
继承向量共享内核异常基类，接口层捕获基类即可完成错误映射。

@Author ByDWL
"""

from app.vector.errors import VectorEmbeddingError, VectorRequestError


class MemoryEmbeddingError(VectorEmbeddingError):
    """
    记忆向量化失败或未配置
    """


class MemoryRequestError(VectorRequestError):
    """
    记忆请求参数非法（候选超限、维度不一致等）
    """
