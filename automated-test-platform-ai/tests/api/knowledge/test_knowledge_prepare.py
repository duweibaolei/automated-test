"""
知识文档入库准备接口测试

@Author ByDWL
"""

import pytest
from httpx import AsyncClient

from app.api.knowledge import knowledge_router
from app.dispatch.modules.knowledge import build_knowledge_prepare_action
from app.models.knowledge.result import KnowledgeChunk, KnowledgePrepareResult
from app.services.knowledge.exceptions import KnowledgeEmbeddingError
from tests.helpers import patch_router_dispatcher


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
        patch_router_dispatcher(
            monkeypatch,
            knowledge_router,
            build_knowledge_prepare_action(FakePrepareService(_prepare_result())),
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
        patch_router_dispatcher(
            monkeypatch,
            knowledge_router,
            build_knowledge_prepare_action(FakePrepareService(error=KnowledgeEmbeddingError("Embedding 未启用"))),
        )

        response = await client.post(
            "/api/knowledge/prepare",
            json={"knowledgeBaseId": 1, "documentId": 2, "content": "内容"},
        )

        assert response.status_code == 200
        body = response.json()
        assert body["code"] == 7101
        assert body["data"] is None
