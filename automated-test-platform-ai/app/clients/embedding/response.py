"""
Embedding 响应解析
只负责解析 OpenAI 兼容响应并按配置维度校验有限值，不发送请求、不处理重试。

@Author ByDWL
"""

import httpx

from app.clients.exceptions import EmbeddingClientError
from app.vector.encoding import is_finite_embedding


def parse_embedding_response(response: httpx.Response, expected: int, dim: int) -> list[list[float]]:
    """
    解析 OpenAI 兼容响应

    参数：
        response: HTTP 响应
        expected: 期望向量条数
        dim: 配置的向量维度

    返回：
        list[list[float]]: 本批向量

    异常：
        EmbeddingClientError: 响应结构或维度不合法
    """
    try:
        payload = response.json()
    except ValueError as exc:
        raise EmbeddingClientError("Embedding 响应不是合法 JSON") from exc

    data = payload.get("data") if isinstance(payload, dict) else None
    if not isinstance(data, list) or len(data) != expected:
        raise EmbeddingClientError(f"Embedding 响应条数与输入不一致，期望 {expected} 条")

    ordered = sorted(data, key=lambda item: item.get("index", 0) if isinstance(item, dict) else 0)
    vectors: list[list[float]] = []
    for item in ordered:
        embedding = item.get("embedding") if isinstance(item, dict) else None
        if not isinstance(embedding, list) or len(embedding) != dim:
            raise EmbeddingClientError(f"Embedding 维度与配置 {dim} 不一致")
        vector = [float(value) for value in embedding]
        if not is_finite_embedding(vector):
            raise EmbeddingClientError("Embedding 返回向量包含非有限值")
        vectors.append(vector)
    return vectors
