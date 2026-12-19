"""
候选集向量打分
默认实现：仅对本次请求下发的候选做全量精确余弦，不做近似检索、不跨请求保留索引。

@Author ByDWL
"""

from collections.abc import Sequence

from app.services.knowledge.ports import ScoredHit, VectorCandidate
from app.services.knowledge.vector_math import cosine_similarity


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
            list[ScoredHit]: 命中列表，按分数降序、同一分数按切片ID升序
        """
        hits = [
            ScoredHit(candidate.chunk_id, cosine_similarity(query, candidate.embedding)) for candidate in candidates
        ]
        hits = [hit for hit in hits if hit.score >= threshold]
        hits.sort(key=lambda hit: (-hit.score, hit.chunk_id))
        return hits[:top_k]
