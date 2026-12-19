"""
知识检索服务测试

@Author ByDWL
"""

import pytest

from app.services.knowledge.exceptions import KnowledgeRequestError
from app.services.knowledge.ports import VectorCandidate
from app.services.knowledge.search_service import KnowledgeSearchService
from app.services.knowledge.vector_store import InMemoryVectorStore


class FakeEmbedding:
    """
    测试用查询向量化实现
    """

    def __init__(self, vector: list[float], model: str = "fake-model") -> None:
        """
        初始化

        参数：
            vector: 查询向量
            model: 模型名
        """
        self._vector = vector
        self._model = model
        self.calls: list[list[str]] = []

    @property
    def model(self) -> str:
        """
        模型名

        返回：
            str: 模型名
        """
        return self._model

    @property
    def dim(self) -> int:
        """
        维度

        返回：
            int: 维度
        """
        return len(self._vector)

    async def embed(self, texts: list[str]) -> list[list[float]]:
        """
        返回固定查询向量

        参数：
            texts: 输入文本

        返回：
            list[list[float]]: 向量
        """
        self.calls.append(list(texts))
        return [self._vector for _ in texts]


def _service(embedding: FakeEmbedding, max_candidates: int = 10) -> KnowledgeSearchService:
    """
    装配检索服务

    参数：
        embedding: 测试向量化实现
        max_candidates: 候选上限

    返回：
        KnowledgeSearchService: 检索服务
    """
    return KnowledgeSearchService(embedding, InMemoryVectorStore(), max_candidates)


class TestKnowledgeSearchService:
    """
    知识检索服务测试
    """

    async def test_ranks_and_filters_candidates(self) -> None:
        """
        应按余弦排序并过滤阈值
        """
        embedding = FakeEmbedding([1.0, 0.0])
        candidates = [
            VectorCandidate(1, [1.0, 0.0]),
            VectorCandidate(2, [0.0, 1.0]),
            VectorCandidate(3, [0.6, 0.8]),
        ]

        result = await _service(embedding).search("查询", 2, 0.5, candidates)

        assert [hit.chunk_id for hit in result.hits] == [1, 3]
        assert result.scored_count == 3
        assert result.embedding_model == "fake-model"

    async def test_empty_candidates_skip_embedding(self) -> None:
        """
        空候选应直接返回且不调用向量化
        """
        embedding = FakeEmbedding([1.0, 0.0])

        result = await _service(embedding).search("查询", 5, 0.0, [])

        assert result.hits == []
        assert result.scored_count == 0
        assert embedding.calls == []

    async def test_candidate_overflow_rejected(self) -> None:
        """
        候选超限应整批拒绝
        """
        candidates = [VectorCandidate(index, [1.0, 0.0]) for index in range(3)]

        with pytest.raises(KnowledgeRequestError):
            await _service(FakeEmbedding([1.0, 0.0]), max_candidates=2).search("查询", 5, 0.0, candidates)

    async def test_dimension_mismatch_rejected(self) -> None:
        """
        候选维度不一致应整批拒绝
        """
        candidates = [VectorCandidate(1, [1.0, 0.0]), VectorCandidate(2, [1.0, 0.0, 0.0])]

        with pytest.raises(KnowledgeRequestError):
            await _service(FakeEmbedding([1.0, 0.0])).search("查询", 5, 0.0, candidates)

    async def test_model_mismatch_rejected(self) -> None:
        """
        请求模型与本地不一致应拒绝
        """
        with pytest.raises(KnowledgeRequestError):
            await _service(FakeEmbedding([1.0, 0.0])).search("查询", 5, 0.0, [], "other-model")

    async def test_ties_ordered_by_chunk_id(self) -> None:
        """
        同分时按切片ID升序
        """
        candidates = [VectorCandidate(9, [1.0, 0.0]), VectorCandidate(4, [1.0, 0.0])]

        result = await _service(FakeEmbedding([1.0, 0.0])).search("查询", 5, 0.9, candidates)

        assert [hit.chunk_id for hit in result.hits] == [4, 9]

    async def test_non_finite_candidate_rejected(self) -> None:
        """
        候选含 NaN 时应返回明确错误而不是静默少召回
        """
        candidates = [VectorCandidate(1, [float("nan"), 0.0]), VectorCandidate(2, [1.0, 0.0])]

        with pytest.raises(KnowledgeRequestError, match="非有限"):
            await _service(FakeEmbedding([1.0, 0.0])).search("查询", 5, 0.0, candidates)

    async def test_threshold_boundaries_keep_expected_hits(self) -> None:
        """
        阈值 1.0 只保留完全同向，-1.0 保留反向候选
        """
        candidates = [VectorCandidate(1, [1.0, 0.0]), VectorCandidate(2, [-1.0, 0.0])]

        highest = await _service(FakeEmbedding([1.0, 0.0])).search("查询", 5, 1.0, candidates)
        lowest = await _service(FakeEmbedding([1.0, 0.0])).search("查询", 5, -1.0, candidates)

        assert [hit.chunk_id for hit in highest.hits] == [1]
        assert [hit.chunk_id for hit in lowest.hits] == [1, 2]
        assert lowest.hits[1].score == pytest.approx(-1.0)
