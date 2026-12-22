"""
请求体量上限测试
覆盖字段条数、字符数、切片数与请求体字节上限，确认超限返回业务错误码而不是 500 或长时阻塞。

@Author ByDWL
"""

from httpx import AsyncClient

from app.core.config import get_settings


class TestFieldLimits:
    """
    字段级上限测试
    """

    async def test_risk_rejects_too_many_files(self, client: AsyncClient) -> None:
        """
        变更文件超过条数上限应返回 422 与位置信息
        """
        response = await client.post(
            "/api/risk-assessment",
            json={"changedFiles": [f"src/File{i}.java" for i in range(201)]},
        )

        assert response.status_code == 422
        body = response.json()
        assert body["code"] == 422
        assert "changed_files" in body["message"] or "changedFiles" in body["message"]

    async def test_risk_rejects_too_long_path(self, client: AsyncClient) -> None:
        """
        单个路径超过字符上限应返回 422
        """
        response = await client.post(
            "/api/risk-assessment",
            json={"changedFiles": ["a" * 1001]},
        )

        assert response.status_code == 422
        assert response.json()["code"] == 422

    async def test_summary_rejects_too_long_diff(self, client: AsyncClient) -> None:
        """
        变更差异超过字符上限应返回 422
        """
        response = await client.post(
            "/api/summary",
            json={"changedFiles": ["a.java"], "diffContent": "a" * 200_001},
        )

        assert response.status_code == 422
        assert response.json()["code"] == 422

    async def test_root_cause_rejects_too_long_log(self, client: AsyncClient) -> None:
        """
        执行日志超过字符上限应返回 422
        """
        response = await client.post(
            "/api/root-cause",
            json={
                "caseName": "登录",
                "errorMessage": "失败",
                "executionLog": "a" * 200_001,
            },
        )

        assert response.status_code == 422
        assert response.json()["code"] == 422

    async def test_knowledge_rejects_too_many_candidates(self, client: AsyncClient) -> None:
        """
        检索候选超过条数上限应返回 422
        """
        candidates = [{"chunkId": index, "dim": 1, "embedding": "x"} for index in range(5001)]
        response = await client.post(
            "/api/knowledge/search",
            json={"query": "登录", "candidates": candidates},
        )

        assert response.status_code == 422
        assert response.json()["code"] == 422

    async def test_prepare_rejects_too_many_chunks(self, client: AsyncClient) -> None:
        """
        切片数量超过上限应返回 400 与知识库业务码，而不是进入向量化
        """
        response = await client.post(
            "/api/knowledge/prepare",
            json={"knowledgeBaseId": 1, "documentId": 2, "content": "a" * 2_000_000},
        )

        assert response.status_code == 400
        body = response.json()
        assert body["code"] == 7102
        assert "切片数量" in body["message"]


class TestRequestBodyLimit:
    """
    请求体字节上限测试
    """

    async def test_body_over_limit_returns_413(
        self,
        client: AsyncClient,
        monkeypatch,
    ) -> None:
        """
        请求体超过配置上限应直接返回 413 与统一响应体
        """
        monkeypatch.setenv("MAX_REQUEST_BYTES", "100")
        get_settings.cache_clear()
        try:
            response = await client.post(
                "/api/risk-assessment",
                json={"changedFiles": ["a.java"], "changeDescription": "a" * 200},
            )
        finally:
            get_settings.cache_clear()

        assert response.status_code == 413
        body = response.json()
        assert body["code"] == 413
        assert "请求体超过上限" in body["message"]
