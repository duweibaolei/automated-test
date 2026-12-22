"""
记忆向量化接口测试

@Author ByDWL
"""

import base64

import pytest
from httpx import AsyncClient

from app.api.knowledge import memory_router
from app.dispatch.modules.knowledge import build_memory_embed_action
from app.models.memory.result import MemoryEmbedResult
from app.services.memory.exceptions import MemoryEmbeddingError
from tests.helpers import patch_router_dispatcher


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


class TestMemoryEmbedApi:
    """
    记忆向量化接口测试
    """

    async def test_embed_returns_camel_case(self, client: AsyncClient, monkeypatch: pytest.MonkeyPatch) -> None:
        """
        向量化接口应返回 camelCase 字段与 base64 向量
        """
        patch_router_dispatcher(
            monkeypatch,
            memory_router,
            build_memory_embed_action(
                FakeEmbedService(
                    MemoryEmbedResult(
                        embedding_model="fake-model",
                        dim=2,
                        vectors=[base64.b64encode(b"\x00" * 8).decode()],
                    )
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
        patch_router_dispatcher(
            monkeypatch,
            memory_router,
            build_memory_embed_action(FakeEmbedService(error=MemoryEmbeddingError("Embedding 未启用"))),
        )

        response = await client.post("/api/memory/embed", json={"texts": ["高风险"]})

        assert response.status_code == 200
        body = response.json()
        assert body["code"] == 7101
        assert body["data"] is None
