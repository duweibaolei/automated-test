"""
记忆语义召回接口测试

@Author ByDWL
"""

import base64

import pytest
from httpx import AsyncClient

from app.api.knowledge import memory_router
from app.dispatch.modules.knowledge import build_memory_search_action
from app.models.memory.result import MemoryHit, MemorySearchResult
from tests.helpers import patch_router_dispatcher


class FakeMemorySearchService:
    """
    测试用记忆召回服务
    """

    def __init__(self, result: MemorySearchResult) -> None:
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
    ) -> MemorySearchResult:
        """
        记录候选并返回预置结果

        参数：
            query: 查询文本
            top_k: 返回条数
            threshold: 阈值
            candidates: 候选
            embedding_model: 模型

        返回：
            MemorySearchResult: 召回结果
        """
        self.candidates = candidates
        return self._result


class TestMemorySearchApi:
    """
    记忆语义召回接口测试
    """

    async def test_search_maps_memory_ids(self, client: AsyncClient, monkeypatch: pytest.MonkeyPatch) -> None:
        """
        召回接口应把命中映射为 memoryId 与分数
        """
        service = FakeMemorySearchService(
            MemorySearchResult(
                hits=[MemoryHit(memory_id=5001, score=0.82)],
                scored_count=1,
                embedding_model="fake-model",
            )
        )
        patch_router_dispatcher(monkeypatch, memory_router, build_memory_search_action(service))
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
        patch_router_dispatcher(
            monkeypatch,
            memory_router,
            build_memory_search_action(
                FakeMemorySearchService(MemorySearchResult(hits=[], scored_count=0, embedding_model="fake-model"))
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
        service = FakeMemorySearchService(MemorySearchResult(hits=[], scored_count=0, embedding_model="fake-model"))
        patch_router_dispatcher(monkeypatch, memory_router, build_memory_search_action(service))

        response = await client.post("/api/memory/search", json={"query": "登录"})

        assert response.status_code == 200
        assert response.json()["data"]["hits"] == []
