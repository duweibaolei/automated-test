"""
记忆召回服务测试

@Author ByDWL
"""

import pytest

from app.services.memory.exceptions import MemoryEmbeddingError, MemoryRequestError
from app.services.memory.search_service import MemorySearchService
from app.vector import InMemoryVectorStore, VectorCandidate, VectorEmbeddingError


class _FakeEmbedding:
    """
    测试用向量化实现
    """

    def __init__(
        self,
        vector: list[float] | None = None,
        error: Exception | None = None,
        model: str = "fake-model",
    ) -> None:
        """
        初始化

        参数：
            vector: 返回向量
            error: 抛出的异常
            model: 模型名称
        """
        self._vector = vector or [1.0, 0.0]
        self._error = error
        self._model = model
        self.calls: list[list[str]] = []

    @property
    def model(self) -> str:
        """
        模型名称

        返回：
            str: 模型名称
        """
        return self._model

    @property
    def dim(self) -> int:
        """
        向量维度

        返回：
            int: 维度
        """
        return len(self._vector)

    async def embed(self, texts: list[str]) -> list[list[float]]:
        """
        返回预置向量

        参数：
            texts: 待向量化文本

        返回：
            list[list[float]]: 向量列表
        """
        self.calls.append(list(texts))
        if self._error is not None:
            raise self._error
        return [list(self._vector) for _ in texts]


class TestMemorySearchService:
    """
    记忆召回服务测试
    """

    async def test_search_maps_memory_ids_by_score(self) -> None:
        """
        命中应按分数降序并映射为记忆ID
        """
        service = MemorySearchService(_FakeEmbedding(), InMemoryVectorStore(), max_candidates=10)
        candidates = [
            VectorCandidate(5002, [0.0, 1.0]),
            VectorCandidate(5001, [1.0, 0.0]),
        ]

        result = await service.search("登录重构", top_k=1, threshold=0.5, candidates=candidates)

        assert result.embedding_model == "fake-model"
        assert result.scored_count == 2
        assert len(result.hits) == 1
        assert result.hits[0].memory_id == 5001
        assert result.hits[0].score == pytest.approx(1.0)

    async def test_search_rejects_model_mismatch(self) -> None:
        """
        期望模型不一致时应拒绝请求
        """
        service = MemorySearchService(_FakeEmbedding(), InMemoryVectorStore(), max_candidates=10)

        with pytest.raises(MemoryRequestError, match="向量模型不一致"):
            await service.search(
                "登录重构",
                top_k=1,
                threshold=0.5,
                candidates=[VectorCandidate(5001, [1.0, 0.0])],
                embedding_model="other-model",
            )

    async def test_search_translates_embedding_failure(self) -> None:
        """
        向量化失败应翻译为记忆领域异常
        """
        embedding = _FakeEmbedding(error=VectorEmbeddingError("Embedding 未启用"))
        service = MemorySearchService(embedding, InMemoryVectorStore(), max_candidates=10)

        with pytest.raises(MemoryEmbeddingError, match="Embedding 未启用"):
            await service.search("登录重构", top_k=1, threshold=0.5, candidates=[VectorCandidate(5001, [1.0, 0.0])])

    async def test_search_without_candidates_skips_embedding(self) -> None:
        """
        无候选时不应调用向量化
        """
        embedding = _FakeEmbedding()
        service = MemorySearchService(embedding, InMemoryVectorStore(), max_candidates=10)

        result = await service.search("登录重构", top_k=3, threshold=0.6, candidates=[])

        assert result.hits == []
        assert result.scored_count == 0
        assert embedding.calls == []
