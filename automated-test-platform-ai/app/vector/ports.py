"""
向量内核协议
编排层只依赖协议，不依赖具体 Embedding 客户端与向量打分实现。

@Author ByDWL
"""

from collections.abc import Sequence
from dataclasses import dataclass
from typing import Protocol


@dataclass(frozen=True)
class VectorCandidate:
    """
    候选向量
    """

    """候选业务 ID（知识切片 ID 或记忆 ID）"""
    candidate_id: int

    """已解码的向量"""
    embedding: Sequence[float]


@dataclass(frozen=True)
class ScoredHit:
    """
    打分命中
    """

    """候选业务 ID"""
    candidate_id: int

    """余弦相似度"""
    score: float


@dataclass(frozen=True)
class VectorSearchResult:
    """
    向量检索结果
    """

    """命中列表，按分数降序"""
    hits: list[ScoredHit]

    """参与打分的候选数量"""
    scored_count: int

    """实际使用的向量模型"""
    embedding_model: str


class EmbeddingPort(Protocol):
    """
    向量化协议
    """

    @property
    def model(self) -> str:
        """
        向量模型名称

        返回：
            str: 模型名称
        """
        ...

    @property
    def dim(self) -> int:
        """
        向量维度

        返回：
            int: 维度
        """
        ...

    async def embed(self, texts: Sequence[str]) -> list[list[float]]:
        """
        批量向量化

        参数：
            texts: 待向量化文本

        返回：
            list[list[float]]: 与输入同序的向量

        异常：
            VectorEmbeddingError: 向量化失败或未配置
        """
        ...


class VectorStorePort(Protocol):
    """
    向量打分协议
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
            list[ScoredHit]: 命中列表
        """
        ...
