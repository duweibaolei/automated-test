"""
记忆向量化服务测试

@Author ByDWL
"""

import base64

import pytest

from app.services.knowledge.exceptions import KnowledgeEmbeddingError
from app.services.memory.embed_service import MemoryEmbedService


class FakeEmbedding:
    """
    测试用向量化协议实现
    """

    def __init__(self, dim: int = 2, model: str = "fake-model", vector_dim: int | None = None) -> None:
        """
        初始化

        参数：
            dim: 配置的向量维度
            model: 模型名称
            vector_dim: 实际返回的向量维度, 默认与配置一致
        """
        self.dim = dim
        self.model = model
        self._vector_dim = dim if vector_dim is None else vector_dim
        self.calls: list[list[str]] = []

    async def embed(self, texts: list[str]) -> list[list[float]]:
        """
        返回固定向量

        参数：
            texts: 文本列表

        返回：
            list[list[float]]: 与输入同序的向量
        """
        self.calls.append(list(texts))
        return [[0.5] * self._vector_dim for _ in texts]


class TestMemoryEmbedService:
    """
    记忆向量化服务测试
    """

    async def test_embed_returns_base64_vectors(self) -> None:
        """
        向量化结果应为小端 float32 字节的 base64
        """
        service = MemoryEmbedService(FakeEmbedding(dim=2))

        result = await service.embed(["高风险 | 需补充回归"])

        assert result.embedding_model == "fake-model"
        assert result.dim == 2
        assert len(result.vectors) == 1
        assert len(base64.b64decode(result.vectors[0])) == 2 * 4

    async def test_embed_empty_texts_returns_empty(self) -> None:
        """
        空文本列表直接返回空结果
        """
        service = MemoryEmbedService(FakeEmbedding())

        result = await service.embed([])

        assert result.vectors == []

    async def test_embed_rejects_dimension_mismatch(self) -> None:
        """
        向量维度与配置不一致时抛出向量化错误
        """
        service = MemoryEmbedService(FakeEmbedding(dim=3, vector_dim=2))

        with pytest.raises(KnowledgeEmbeddingError):
            await service.embed(["高风险"])
