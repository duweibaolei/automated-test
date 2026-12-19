"""
知识检索服务
只做查询向量化与候选打分；候选由 Java 从存储读出后随请求下发。

@Author ByDWL
"""

from collections.abc import Sequence

from app.models.knowledge.result import KnowledgeHit, KnowledgeSearchResult
from app.services.knowledge.exceptions import KnowledgeEmbeddingError, KnowledgeRequestError
from app.services.knowledge.ports import EmbeddingPort, VectorCandidate, VectorStorePort
from app.services.knowledge.vector_math import is_finite_embedding


class KnowledgeSearchService:
    """
    知识检索服务
    """

    def __init__(
        self,
        embedding: EmbeddingPort,
        store: VectorStorePort,
        max_candidates: int,
    ) -> None:
        """
        初始化服务

        参数：
            embedding: 向量化协议实现
            store: 打分协议实现
            max_candidates: 单请求候选上限
        """
        self._embedding = embedding
        self._store = store
        self._max_candidates = max_candidates

    async def search(
        self,
        query: str,
        top_k: int,
        threshold: float,
        candidates: Sequence[VectorCandidate],
        embedding_model: str = "",
    ) -> KnowledgeSearchResult:
        """
        执行检索

        参数：
            query: 查询文本
            top_k: 返回条数上限
            threshold: 相似度阈值
            candidates: 候选向量
            embedding_model: 期望模型；非空且不一致时拒绝

        返回：
            KnowledgeSearchResult: 检索结果

        异常：
            KnowledgeRequestError: 候选超限、模型不一致或维度不一致
            KnowledgeEmbeddingError: 查询向量化失败
        """
        expected_model = embedding_model.strip()
        if expected_model and expected_model != self._embedding.model:
            raise KnowledgeRequestError(f"向量模型不一致：请求 {expected_model}，本地 {self._embedding.model}")

        if len(candidates) > self._max_candidates:
            raise KnowledgeRequestError(f"候选数量 {len(candidates)} 超过上限 {self._max_candidates}")

        if not candidates:
            return KnowledgeSearchResult(
                hits=[],
                scored_count=0,
                embedding_model=self._embedding.model,
            )

        vectors = await self._embedding.embed([query])
        if len(vectors) != 1 or len(vectors[0]) != self._embedding.dim:
            raise KnowledgeEmbeddingError("查询向量维度与配置不一致")

        query_vector = vectors[0]
        if not is_finite_embedding(query_vector):
            raise KnowledgeEmbeddingError("查询向量包含非有限值")
        for candidate in candidates:
            if len(candidate.embedding) != len(query_vector):
                raise KnowledgeRequestError(
                    f"候选 {candidate.chunk_id} 维度 {len(candidate.embedding)} 与查询维度 "
                    f"{len(query_vector)} 不一致"
                )
            if not is_finite_embedding(candidate.embedding):
                raise KnowledgeRequestError(f"候选 {candidate.chunk_id} 向量包含非有限值")

        hits = self._store.rank(query_vector, candidates, top_k, threshold)
        return KnowledgeSearchResult(
            hits=[KnowledgeHit(chunk_id=hit.chunk_id, score=hit.score) for hit in hits],
            scored_count=len(candidates),
            embedding_model=self._embedding.model,
        )
