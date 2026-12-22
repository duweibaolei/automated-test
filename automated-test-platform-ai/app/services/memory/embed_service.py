"""
记忆向量化服务
只做文本向量化与编码；记忆落库、去重、置信度与召回编排均由 Java 承担。

@Author ByDWL
"""

from collections.abc import Sequence

from app.models.memory.result import MemoryEmbedResult
from app.services.memory.exceptions import MemoryEmbeddingError
from app.vector.encoding import encode_embedding
from app.vector.errors import VectorEmbeddingError
from app.vector.ports import EmbeddingPort


class MemoryEmbedService:
    """
    记忆向量化服务
    """

    def __init__(self, embedding: EmbeddingPort) -> None:
        """
        初始化服务

        参数：
            embedding: 向量化协议实现
        """
        self._embedding = embedding

    async def embed(self, texts: Sequence[str]) -> MemoryEmbedResult:
        """
        向量化记忆文本

        参数：
            texts: 记忆文本列表

        返回：
            MemoryEmbedResult: 与输入同序的 base64 向量

        异常：
            MemoryEmbeddingError: 向量化失败或维度与配置不一致
        """
        dim = self._embedding.dim
        if not texts:
            return MemoryEmbedResult(embedding_model=self._embedding.model, dim=dim, vectors=[])

        try:
            vectors = await self._embedding.embed(texts)
        except MemoryEmbeddingError:
            raise
        except VectorEmbeddingError as exc:
            raise MemoryEmbeddingError(exc.message) from exc
        if len(vectors) != len(texts):
            raise MemoryEmbeddingError("记忆向量条数与输入不一致")
        for vector in vectors:
            if len(vector) != dim:
                raise MemoryEmbeddingError(f"记忆向量维度与配置 {dim} 不一致")
        return MemoryEmbedResult(
            embedding_model=self._embedding.model,
            dim=dim,
            vectors=[encode_embedding(vector) for vector in vectors],
        )
