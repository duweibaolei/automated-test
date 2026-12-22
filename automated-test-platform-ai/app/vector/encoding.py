"""
向量编解码与相似度
与 Java 侧约定：向量以 MEDIUMBLOB 存储为小端 float32，HTTP 传输使用同字节的 base64。

@Author ByDWL
"""

import base64
import math
import sys
from array import array
from collections.abc import Sequence

from app.vector.errors import VectorRequestError
from app.vector.ports import VectorCandidate

_FLOAT_SIZE = 4


def encode_embedding(values: Sequence[float]) -> str:
    """
    编码向量为 base64

    参数：
        values: 向量分量

    返回：
        str: 小端 float32 字节的 base64
    """
    buffer = array("f", values)
    if sys.byteorder == "big":
        buffer.byteswap()
    return base64.b64encode(buffer.tobytes()).decode("ascii")


def decode_embedding(value: str, dim: int) -> list[float]:
    """
    解码 base64 向量

    参数：
        value: 小端 float32 字节的 base64
        dim: 期望维度

    返回：
        list[float]: 向量分量

    异常：
        ValueError: base64 非法、字节长度与维度不匹配或包含非有限值
    """
    if dim <= 0:
        raise ValueError("向量维度必须为正数")
    try:
        raw = base64.b64decode(value.encode("ascii"), validate=True)
    except (ValueError, UnicodeEncodeError) as exc:
        raise ValueError(f"向量 base64 非法：{exc}") from exc

    expected = dim * _FLOAT_SIZE
    if len(raw) != expected:
        raise ValueError(f"向量字节长度 {len(raw)} 与维度 {dim} 不匹配")

    buffer = array("f")
    buffer.frombytes(raw)
    if sys.byteorder == "big":
        buffer.byteswap()
    values = buffer.tolist()
    if not is_finite_embedding(values):
        raise ValueError("向量包含非有限值")
    return values


def decode_candidate(candidate_id: int, embedding: str, dim: int) -> VectorCandidate:
    """
    解码候选向量并构造候选对象

    参数：
        candidate_id: 候选业务 ID
        embedding: 向量 base64
        dim: 期望维度

    返回：
        VectorCandidate: 候选向量

    异常：
        VectorRequestError: base64 或维度不合法
    """
    try:
        decoded = decode_embedding(embedding, dim)
    except ValueError as exc:
        raise VectorRequestError(str(exc)) from exc
    return VectorCandidate(candidate_id=candidate_id, embedding=decoded)


def is_finite_embedding(values: Sequence[float]) -> bool:
    """
    判断向量是否全部为有限值

    参数：
        values: 向量分量

    返回：
        bool: 全部为有限值时返回 True
    """
    return all(math.isfinite(value) for value in values)


def cosine_similarity(left: Sequence[float], right: Sequence[float]) -> float:
    """
    计算余弦相似度

    参数：
        left: 向量一
        right: 向量二

    返回：
        float: 相似度；任一向量为零向量时返回 0

    异常：
        ValueError: 维度不一致、向量包含非有限值或结果非有限
    """
    if len(left) != len(right):
        raise ValueError(f"向量维度不一致：{len(left)} != {len(right)}")
    if not is_finite_embedding(left) or not is_finite_embedding(right):
        raise ValueError("向量包含非有限值")

    dot = 0.0
    left_norm = 0.0
    right_norm = 0.0
    for a, b in zip(left, right, strict=True):
        dot += a * b
        left_norm += a * a
        right_norm += b * b

    if left_norm == 0.0 or right_norm == 0.0:
        return 0.0
    score = dot / (math.sqrt(left_norm) * math.sqrt(right_norm))
    if not math.isfinite(score):
        raise ValueError("相似度计算结果非有限")
    return score
