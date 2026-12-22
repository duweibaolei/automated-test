"""
知识语义检索接口测试

@Author ByDWL
"""

import pytest
from httpx import AsyncClient

from app.api.knowledge import knowledge_router
from app.dispatch.modules.knowledge import build_knowledge_search_action
from app.models.knowledge.result import KnowledgeHit, KnowledgeSearchResult
from tests.helpers import patch_router_dispatcher


class FakeSearchService:
    """
    测试用知识检索服务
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


class TestKnowledgeSearchApi:
    """
    知识检索接口测试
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
        patch_router_dispatcher(monkeypatch, knowledge_router, build_knowledge_search_action(service))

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
        patch_router_dispatcher(
            monkeypatch,
            knowledge_router,
            build_knowledge_search_action(
                FakeSearchService(KnowledgeSearchResult(hits=[], scored_count=0, embedding_model="fake-model"))
            ),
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
