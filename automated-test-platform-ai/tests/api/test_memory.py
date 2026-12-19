"""
记忆接口测试
<p>
路由测试通过替换路由模块中的组合根工厂注入假服务，避免依赖真实 Embedding。
</p>

@Author ByDWL
"""

import base64

import pytest
from httpx import AsyncClient

from app.models.knowledge.result import KnowledgeHit, KnowledgeSearchResult
from app.models.memory.result import MemoryEmbedResult
from app.services.knowledge.exceptions import KnowledgeEmbeddingError


class FakeEmbedService:
    """
    测试用记忆向量化服务
    """

    def __init__(self, result: MemoryEmbedResult | None = None, error: Exception | None = None) -> None:
        """
        初始化

        参数：
            result: 返回结果
            error: 抛出的异常
        """
        self._result = result
        self._error = error

    async def embed(self, texts: list[str]) -> MemoryEmbedResult:
        """
        返回预置结果

        参数：
            texts: 文本列表

        返回：
            MemoryEmbedResult: 向量化结果
        """
        if self._error is not None:
            raise self._error
        assert self._result is not None
        return self._result


class FakeMemorySearchService:
    """
    测试用记忆召回服务
    """

    def __init__(self, result: KnowledgeSearchResult) -> None:
        """
        初始化

        参数：
            result: 返回结果
        """
        self._result = result
        self.candidates: list[object] = []

    async def search(
        self,
        query: str,
        top_k: int,
        threshold: float,
        candidates: list[object],
        embedding_model: str = "",
    ) -> KnowledgeSearchResult:
        """
        记录候选并返回预置结果

        参数：
            query: 查询文本
            top_k: 返回条数
            threshold: 阈值
            candidates: 候选
            embedding_model: 模型

        返回：
            KnowledgeSearchResult: 检索结果
        """
        self.candidates = candidates
        return self._result


class TestMemoryEmbedApi:
    """
    记忆向量化接口测试
    """

    async def test_embed_returns_camel_case(self, client: AsyncClient, monkeypatch: pytest.MonkeyPatch) -> None:
        """
        向量化接口应返回 camelCase 字段与 base64 向量
        """
        monkeypatch.setattr(
            "app.api.memory_router.get_memory_embed_service",
            lambda: FakeEmbedService(
                MemoryEmbedResult(
                    embedding_model="fake-model",
                    dim=2,
                    vectors=[base64.b64encode(b"\x00" * 8).decode()],
                )
            ),
        )

        response = await client.post("/api/memory/embed", json={"texts": ["service/login\n高风险"]})

        assert response.status_code == 200
        data = response.json()["data"]
        assert data["embeddingModel"] == "fake-model"
        assert data["dim"] == 2
        assert len(base64.b64decode(data["vectors"][0])) == 8

    async def test_embed_rejects_empty_texts(self, client: AsyncClient) -> None:
        """
        空文本列表应被参数校验拒绝
        """
        response = await client.post("/api/memory/embed", json={"texts": []})

        assert response.status_code == 422
        body = response.json()
        assert body["code"] == 422
        assert "请求参数校验失败" in body["message"]
        assert body["data"] is None

    async def test_embed_failure_returns_business_code(
        self, client: AsyncClient, monkeypatch: pytest.MonkeyPatch
    ) -> None:
        """
        向量化失败应返回业务错误码 7101
        """
        monkeypatch.setattr(
            "app.api.memory_router.get_memory_embed_service",
            lambda: FakeEmbedService(error=KnowledgeEmbeddingError("Embedding 未启用")),
        )

        response = await client.post("/api/memory/embed", json={"texts": ["高风险"]})

        assert response.status_code == 200
        body = response.json()
        assert body["code"] == 7101
        assert body["data"] is None


class TestMemorySearchApi:
    """
    记忆语义召回接口测试
    """

    async def test_search_maps_memory_ids(
        self, client: AsyncClient, monkeypatch: pytest.MonkeyPatch
    ) -> None:
        """
        召回接口应把命中映射为 memoryId 与分数
        """
        service = FakeMemorySearchService(
            KnowledgeSearchResult(
                hits=[KnowledgeHit(chunk_id=5001, score=0.82)],
                scored_count=1,
                embedding_model="fake-model",
            )
        )
        monkeypatch.setattr("app.api.memory_router.get_knowledge_search_service", lambda: service)
        embedding = base64.b64encode(b"\x00" * 8).decode()

        response = await client.post(
            "/api/memory/search",
            json={
                "query": "登录模块重构",
                "candidates": [{"memoryId": 5001, "dim": 2, "embedding": embedding}],
            },
        )

        assert response.status_code == 200
        data = response.json()["data"]
        assert data["hits"][0]["memoryId"] == 5001
        assert data["hits"][0]["score"] == 0.82
        assert data["scoredCount"] == 1
        assert len(service.candidates) == 1

    async def test_search_rejects_invalid_candidate_vector(
        self, client: AsyncClient, monkeypatch: pytest.MonkeyPatch
    ) -> None:
        """
        候选向量非法应返回 400 与 7102
        """
        monkeypatch.setattr(
            "app.api.memory_router.get_knowledge_search_service",
            lambda: FakeMemorySearchService(
                KnowledgeSearchResult(hits=[], scored_count=0, embedding_model="fake-model")
            ),
        )

        response = await client.post(
            "/api/memory/search",
            json={
                "query": "登录",
                "candidates": [{"memoryId": 1, "dim": 3, "embedding": "not-base64!!"}],
            },
        )

        assert response.status_code == 400
        body = response.json()
        assert body["code"] == 7102

    async def test_search_without_candidates_returns_empty_hits(
        self, client: AsyncClient, monkeypatch: pytest.MonkeyPatch
    ) -> None:
        """
        无候选时不应调用打分链路并返回空命中
        """
        service = FakeMemorySearchService(
            KnowledgeSearchResult(hits=[], scored_count=0, embedding_model="fake-model")
        )
        monkeypatch.setattr("app.api.memory_router.get_knowledge_search_service", lambda: service)

        response = await client.post("/api/memory/search", json={"query": "登录"})

        assert response.status_code == 200
        assert response.json()["data"]["hits"] == []
