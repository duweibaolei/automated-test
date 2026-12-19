"""
知识库接口测试
<p>
路由测试通过替换路由模块中的组合根工厂注入假服务，避免依赖真实 Embedding。
</p>

@Author ByDWL
"""

import pytest
from httpx import AsyncClient

from app.models.knowledge.result import (
    KnowledgeChunk,
    KnowledgeHit,
    KnowledgePrepareResult,
    KnowledgeSearchResult,
)
from app.services.knowledge.exceptions import KnowledgeEmbeddingError


class FakePrepareService:
    """
    测试用入库准备服务
    """

    def __init__(self, result: KnowledgePrepareResult | None = None, error: Exception | None = None) -> None:
        """
        初始化

        参数：
            result: 返回结果
            error: 抛出的异常
        """
        self._result = result
        self._error = error

    async def prepare(self, content: str) -> KnowledgePrepareResult:
        """
        返回预置结果

        参数：
            content: 文档正文

        返回：
            KnowledgePrepareResult: 准备结果
        """
        if self._error is not None:
            raise self._error
        assert self._result is not None
        return self._result


class FakeSearchService:
    """
    测试用检索服务
    """

    def __init__(self, result: KnowledgeSearchResult) -> None:
        """
        初始化

        参数：
            result: 返回结果
        """
        self._result = result
        self.calls: list[str] = []

    async def search(
        self,
        query: str,
        top_k: int,
        threshold: float,
        candidates: list[object],
        embedding_model: str = "",
    ) -> KnowledgeSearchResult:
        """
        返回预置结果

        参数：
            query: 查询文本
            top_k: 返回条数
            threshold: 阈值
            candidates: 候选
            embedding_model: 模型

        返回：
            KnowledgeSearchResult: 检索结果
        """
        self.calls.append(query)
        return self._result


def _prepare_result() -> KnowledgePrepareResult:
    """
    构造准备结果

    返回：
        KnowledgePrepareResult: 准备结果
    """
    return KnowledgePrepareResult(
        document_checksum="a" * 64,
        char_count=4,
        chunk_count=1,
        embedding_model="fake-model",
        dim=2,
        chunks=[
            KnowledgeChunk(
                chunk_index=0,
                content="内容",
                content_checksum="b" * 64,
                embedding="AAAAAA==",
            )
        ],
    )


class TestKnowledgePrepareApi:
    """
    入库准备接口测试
    """

    async def test_prepare_returns_camel_case(
        self,
        client: AsyncClient,
        monkeypatch: pytest.MonkeyPatch,
    ) -> None:
        """
        准备接口应返回 camelCase 字段
        """
        monkeypatch.setattr(
            "app.api.knowledge_router.get_knowledge_prepare_service",
            lambda: FakePrepareService(_prepare_result()),
        )

        response = await client.post(
            "/api/knowledge/prepare",
            json={
                "knowledgeBaseId": 1,
                "documentId": 2,
                "title": "说明",
                "content": "内容",
            },
        )

        assert response.status_code == 200
        data = response.json()["data"]
        assert data["documentChecksum"] == "a" * 64
        assert data["chunkCount"] == 1
        assert data["embeddingModel"] == "fake-model"
        assert data["chunks"][0]["chunkIndex"] == 0
        assert "document_checksum" not in data

    async def test_prepare_embedding_error_returns_business_code(
        self,
        client: AsyncClient,
        monkeypatch: pytest.MonkeyPatch,
    ) -> None:
        """
        向量化失败应返回业务错误码 7101
        """
        monkeypatch.setattr(
            "app.api.knowledge_router.get_knowledge_prepare_service",
            lambda: FakePrepareService(error=KnowledgeEmbeddingError("Embedding 未启用")),
        )

        response = await client.post(
            "/api/knowledge/prepare",
            json={"knowledgeBaseId": 1, "documentId": 2, "content": "内容"},
        )

        assert response.status_code == 200
        body = response.json()
        assert body["code"] == 7101
        assert body["data"] is None


class TestKnowledgeSearchApi:
    """
    检索接口测试
    """

    async def test_search_returns_hits(
        self,
        client: AsyncClient,
        monkeypatch: pytest.MonkeyPatch,
    ) -> None:
        """
        检索接口应返回命中列表
        """
        service = FakeSearchService(
            KnowledgeSearchResult(
                hits=[KnowledgeHit(chunk_id=7, score=0.9)],
                scored_count=1,
                embedding_model="fake-model",
            )
        )
        monkeypatch.setattr("app.api.knowledge_router.get_knowledge_search_service", lambda: service)

        response = await client.post("/api/knowledge/search", json={"query": "登录"})

        assert response.status_code == 200
        data = response.json()["data"]
        assert data["hits"][0]["chunkId"] == 7
        assert data["scoredCount"] == 1
        assert service.calls == ["登录"]

    async def test_search_rejects_invalid_candidate_vector(
        self,
        client: AsyncClient,
        monkeypatch: pytest.MonkeyPatch,
    ) -> None:
        """
        候选向量非法应返回 400 与 7102
        """
        monkeypatch.setattr(
            "app.api.knowledge_router.get_knowledge_search_service",
            lambda: FakeSearchService(KnowledgeSearchResult(hits=[], scored_count=0, embedding_model="fake-model")),
        )

        response = await client.post(
            "/api/knowledge/search",
            json={
                "query": "登录",
                "candidates": [{"chunkId": 1, "dim": 3, "embedding": "not-base64!!"}],
            },
        )

        assert response.status_code == 400
        body = response.json()
        assert body["code"] == 7102
