"""
向量共享内核
提供向量化端口、候选集打分、编解码与余弦相似度等无业务语义能力；
知识与记忆业务域只依赖本包，彼此之间不产生直接依赖。

@Author ByDWL
"""

from app.vector.encoding import (
    cosine_similarity,
    decode_candidate,
    decode_embedding,
    encode_embedding,
    is_finite_embedding,
)
from app.vector.errors import VectorEmbeddingError, VectorError, VectorRequestError
from app.vector.ports import (
    EmbeddingPort,
    ScoredHit,
    VectorCandidate,
    VectorSearchResult,
    VectorStorePort,
)
from app.vector.search import InMemoryVectorStore, VectorRetriever

__all__ = [
    "EmbeddingPort",
    "InMemoryVectorStore",
    "ScoredHit",
    "VectorCandidate",
    "VectorEmbeddingError",
    "VectorError",
    "VectorRequestError",
    "VectorRetriever",
    "VectorSearchResult",
    "VectorStorePort",
    "cosine_similarity",
    "decode_candidate",
    "decode_embedding",
    "encode_embedding",
    "is_finite_embedding",
]
