"""
候选集向量打分与通用检索
默认实现：仅对本次请求下发的候选做全量精确余弦，不做近似检索、不跨请求保留索引。

@Author ByDWL
"""

from collections.abc import Sequence

from app.vector.encoding import cosine_similarity, is_finite_embedding
from app.vector.errors import VectorEmbeddingError, VectorRequestError
from app.vector.ports import (
    EmbeddingPort,
    ScoredHit,
    VectorCandidate,
    VectorSearchResult,
    VectorStorePort,
)


class InMemoryVectorStore:
    """
    按请求候选集打分
    """

    def rank(
        self,
        query: Sequence[float],
        candidates: Sequence[VectorCandidate],
        top_k: int,
        threshold: float,
    ) -> list[ScoredHit]:
        """
        按查询向量对候选打分并取 top-k

        参数：
            query: 查询向量
            candidates: 候选向量
            top_k: 返回条数上限
            threshold: 相似度阈值

        返回：
            list[ScoredHit]: 命中列表，按分数降序、同一分数按候选ID升序
        """
        hits = [
            ScoredHit(candidate.candidate_id, cosine_similarity(query, candidate.embedding)) for candidate in candidates
        ]
        hits = [hit for hit in hits if hit.score >= threshold]
        hits.sort(key=lambda hit: (-hit.score, hit.candidate_id))
        return hits[:top_k]


class VectorRetriever:
    """
    通用向量检索器
    负责校验请求模型与候选维度、调用向量化端口并对候选集精确打分，
    不感知知识或记忆等业务语义。
    """

    def __init__(
        self,
        embedding: EmbeddingPort,
        store: VectorStorePort,
        max_candidates: int,
    ) -> None:
        """
        初始化检索器

        参数：
            embedding: 向量化协议实现
            store: 打分协议实现
            max_candidates: 单请求候选上限
        """
        self._embedding = embedding
        self._store = store
        self._max_candidates = max_candidates

    async def retrieve(
        self,
        query: str,
        top_k: int,
        threshold: float,
        candidates: Sequence[VectorCandidate],
        embedding_model: str = "",
    ) -> VectorSearchResult:
        """
        执行向量检索

        参数：
            query: 查询文本
            top_k: 返回条数上限
            threshold: 相似度阈值
            candidates: 候选向量
            embedding_model: 期望模型；非空且不一致时拒绝

        返回：
            VectorSearchResult: 检索结果

        异常：
            VectorRequestError: 候选超限、模型不一致或维度不一致
            VectorEmbeddingError: 查询向量化失败
        """
        self._validate_request(candidates, embedding_model)
        if not candidates:
            return VectorSearchResult(hits=[], scored_count=0, embedding_model=self._embedding.model)

        query_vector = await self._embed_query(query)
        for candidate in candidates:
            self._validate_candidate(candidate, len(query_vector))
        hits = self._store.rank(query_vector, candidates, top_k, threshold)
        return VectorSearchResult(
            hits=hits,
            scored_count=len(candidates),
            embedding_model=self._embedding.model,
        )

    def _validate_request(self, candidates: Sequence[VectorCandidate], embedding_model: str) -> None:
        """
        校验模型一致性与候选数量上限

        参数：
            candidates: 候选向量
            embedding_model: 期望模型

        异常：
            VectorRequestError: 模型不一致或候选超限
        """
        expected_model = embedding_model.strip()
        if expected_model and expected_model != self._embedding.model:
            raise VectorRequestError(f"向量模型不一致：请求 {expected_model}，本地 {self._embedding.model}")
        if len(candidates) > self._max_candidates:
            raise VectorRequestError(f"候选数量 {len(candidates)} 超过上限 {self._max_candidates}")

    async def _embed_query(self, query: str) -> list[float]:
        """
        向量化查询并校验维度与有限值

        参数：
            query: 查询文本

        返回：
            list[float]: 查询向量

        异常：
            VectorEmbeddingError: 向量化失败或维度不符
        """
        vectors = await self._embedding.embed([query])
        if len(vectors) != 1 or len(vectors[0]) != self._embedding.dim:
            raise VectorEmbeddingError("查询向量维度与配置不一致")
        query_vector = vectors[0]
        if not is_finite_embedding(query_vector):
            raise VectorEmbeddingError("查询向量包含非有限值")
        return query_vector

    def _validate_candidate(self, candidate: VectorCandidate, query_dim: int) -> None:
        """
        校验候选向量维度与有限值

        参数：
            candidate: 候选向量
            query_dim: 查询向量维度

        异常：
            VectorRequestError: 维度不一致或包含非有限值
        """
        if len(candidate.embedding) != query_dim:
            raise VectorRequestError(
                f"候选 {candidate.candidate_id} 维度 {len(candidate.embedding)} 与查询维度 {query_dim} 不一致"
            )
        if not is_finite_embedding(candidate.embedding):
            raise VectorRequestError(f"候选 {candidate.candidate_id} 向量包含非有限值")
