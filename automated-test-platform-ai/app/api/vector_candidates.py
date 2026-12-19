"""
向量候选构造
统一处理知识切片与记忆候选的向量解码及请求参数异常。

@Author ByDWL
"""

from app.services.knowledge.exceptions import KnowledgeRequestError
from app.services.knowledge.ports import VectorCandidate
from app.services.knowledge.vector_math import decode_embedding


def to_vector_candidate(candidate_id: int, embedding: str, dim: int) -> VectorCandidate:
    """
    构造候选向量

    参数：
        candidate_id: 候选业务 ID
        embedding: 向量 base64
        dim: 期望维度

    返回：
        VectorCandidate: 候选向量

    异常：
        KnowledgeRequestError: base64 或维度不合法
    """
    try:
        decoded_embedding = decode_embedding(embedding, dim)
    except ValueError as exc:
        raise KnowledgeRequestError(str(exc)) from exc
    return VectorCandidate(chunk_id=candidate_id, embedding=decoded_embedding)
