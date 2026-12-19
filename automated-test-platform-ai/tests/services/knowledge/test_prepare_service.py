"""
文档入库准备服务测试

@Author ByDWL
"""

import hashlib

import pytest

from app.services.knowledge.exceptions import KnowledgeEmbeddingError, KnowledgeRequestError
from app.services.knowledge.prepare_service import KnowledgePrepareService
from app.services.knowledge.vector_math import decode_embedding


class FakeEmbedding:
    """
    测试用向量化实现
    """

    def __init__(
        self,
        dim: int = 4,
        model: str = "fake-model",
        error: Exception | None = None,
        short_result: bool = False,
    ) -> None:
        """
        初始化

        参数：
            dim: 维度
            model: 模型名
            error: 抛出的异常
            short_result: 是否少返回一条向量
        """
        self._dim = dim
        self._model = model
        self._error = error
        self._short_result = short_result
        self.calls: list[list[str]] = []

    @property
    def model(self) -> str:
        """
        模型名

        返回：
            str: 模型名
        """
        return self._model

    @property
    def dim(self) -> int:
        """
        维度

        返回：
            int: 维度
        """
        return self._dim

    async def embed(self, texts: list[str]) -> list[list[float]]:
        """
        返回固定向量

        参数：
            texts: 输入文本

        返回：
            list[list[float]]: 向量
        """
        self.calls.append(list(texts))
        if self._error is not None:
            raise self._error
        count = len(texts) - 1 if self._short_result else len(texts)
        return [[float(index + 1)] * self._dim for index in range(count)]


class TestKnowledgePrepareService:
    """
    文档入库准备服务测试
    """

    async def test_prepares_chunks_with_checksums_and_vectors(self) -> None:
        """
        应返回切片、校验和与可解码向量
        """
        embedding = FakeEmbedding(dim=4)
        result = await KnowledgePrepareService(embedding, max_chars=10, overlap=2).prepare("一二三四五六七八九十十一")

        assert result.document_checksum == hashlib.sha256("一二三四五六七八九十十一".encode()).hexdigest()
        assert result.char_count == 12
        assert result.chunk_count == len(result.chunks) >= 2
        assert result.embedding_model == "fake-model"
        assert result.dim == 4
        for chunk in result.chunks:
            assert chunk.content_checksum == hashlib.sha256(chunk.content.encode()).hexdigest()
            assert len(decode_embedding(chunk.embedding, 4)) == 4

    async def test_empty_content_rejected(self) -> None:
        """
        纯空白正文应被拒绝
        """
        with pytest.raises(KnowledgeRequestError):
            await KnowledgePrepareService(FakeEmbedding()).prepare("   ")

    async def test_embedding_error_propagates(self) -> None:
        """
        向量化失败应向上传递
        """
        with pytest.raises(KnowledgeEmbeddingError):
            await KnowledgePrepareService(FakeEmbedding(error=KnowledgeEmbeddingError("boom"))).prepare("内容")

    async def test_vector_count_mismatch_rejected(self) -> None:
        """
        向量条数与切片数不一致应报错
        """
        with pytest.raises(KnowledgeEmbeddingError):
            await KnowledgePrepareService(FakeEmbedding(short_result=True), max_chars=5, overlap=1).prepare(
                "一二三四五六"
            )
