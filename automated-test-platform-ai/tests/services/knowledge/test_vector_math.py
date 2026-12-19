"""
向量编解码与相似度测试

@Author ByDWL
"""

import pytest

from app.services.knowledge.vector_math import cosine_similarity, decode_embedding, encode_embedding


class TestVectorMath:
    """
    向量编解码与相似度测试
    """

    def test_encode_decode_roundtrip(self) -> None:
        """
        base64 编解码应可逆
        """
        vector = [0.5, -0.25, 1.0]
        encoded = encode_embedding(vector)

        decoded = decode_embedding(encoded, 3)

        assert decoded == pytest.approx(vector)

    def test_decode_rejects_wrong_length(self) -> None:
        """
        字节长度与维度不匹配时应报错
        """
        encoded = encode_embedding([0.1, 0.2, 0.3])

        with pytest.raises(ValueError):
            decode_embedding(encoded, 2)

    def test_decode_rejects_invalid_base64(self) -> None:
        """
        非法 base64 应报错
        """
        with pytest.raises(ValueError):
            decode_embedding("not-base64!!", 3)

    def test_cosine_similarity_values(self) -> None:
        """
        余弦相似度应符合基本性质
        """
        assert cosine_similarity([1.0, 0.0], [1.0, 0.0]) == pytest.approx(1.0)
        assert cosine_similarity([1.0, 0.0], [0.0, 1.0]) == pytest.approx(0.0)
        assert cosine_similarity([0.0, 0.0], [1.0, 0.0]) == pytest.approx(0.0)

    def test_cosine_similarity_rejects_dimension_mismatch(self) -> None:
        """
        维度不一致应报错
        """
        with pytest.raises(ValueError):
            cosine_similarity([1.0, 0.0], [1.0, 0.0, 0.0])

    def test_decode_rejects_non_finite_values(self) -> None:
        """
        编码含 NaN 的向量在解码时应被拒绝
        """
        encoded = encode_embedding([float("nan"), 0.0, 0.0])

        with pytest.raises(ValueError, match="非有限"):
            decode_embedding(encoded, 3)

    def test_cosine_similarity_rejects_non_finite_values(self) -> None:
        """
        向量含 NaN 或 inf 时不应返回被阈值静默过滤的分数
        """
        with pytest.raises(ValueError, match="非有限"):
            cosine_similarity([float("nan"), 0.0], [1.0, 0.0])
        with pytest.raises(ValueError, match="非有限"):
            cosine_similarity([1.0, 0.0], [float("inf"), 0.0])
