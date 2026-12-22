"""
记忆语义召回服务
只做查询向量化与候选打分；候选记忆由 Java 从存储读出后随请求下发。

@Author ByDWL
"""

from collections.abc import Sequence

from app.models.memory.result import MemoryHit, MemorySearchResult
from app.services.memory.exceptions import MemoryEmbeddingError, MemoryRequestError
from app.vector.errors import VectorEmbeddingError, VectorRequestError
from app.vector.ports import EmbeddingPort, VectorCandidate, VectorStorePort
from app.vector.search import VectorRetriever


class MemorySearchService:
    """
    记忆语义召回服务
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
        self._retriever = VectorRetriever(embedding, store, max_candidates)

    async def search(
        self,
        query: str,
        top_k: int,
        threshold: float,
        candidates: Sequence[VectorCandidate],
        embedding_model: str = "",
    ) -> MemorySearchResult:
        """
        执行记忆语义召回

        参数：
            query: 查询文本
            top_k: 返回条数上限
            threshold: 相似度阈值
            candidates: 候选向量
            embedding_model: 期望模型；非空且不一致时拒绝

        返回：
            MemorySearchResult: 召回结果

        异常：
            MemoryRequestError: 候选超限、模型不一致或维度不一致
            MemoryEmbeddingError: 查询向量化失败
        """
        try:
            result = await self._retriever.retrieve(query, top_k, threshold, candidates, embedding_model)
        except VectorRequestError as exc:
            raise MemoryRequestError(exc.message) from exc
        except VectorEmbeddingError as exc:
            raise MemoryEmbeddingError(exc.message) from exc
        return MemorySearchResult(
            hits=[MemoryHit(memory_id=hit.candidate_id, score=hit.score) for hit in result.hits],
            scored_count=result.scored_count,
            embedding_model=result.embedding_model,
        )
