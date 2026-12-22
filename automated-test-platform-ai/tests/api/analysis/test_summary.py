"""
变更摘要接口测试

@Author ByDWL
"""

from httpx import AsyncClient


class TestChangeSummary:
    """
    变更摘要接口测试
    """

    async def test_summary_returns_camel_case_fields(self, client: AsyncClient) -> None:
        """
        摘要接口应返回 camelCase 字段
        """
        response = await client.post(
            "/api/summary",
            json={
                "changedFiles": ["src/views/login/index.vue", "src/service/UserService.java"],
                "diffContent": "+ const token = ref('')",
            },
        )
        assert response.status_code == 200

        data = response.json()["data"]
        assert data["summary"]
        assert data["testSuggestions"]
        assert data["changedFiles"] == ["src/views/login/index.vue", "src/service/UserService.java"]
        assert data["source"] == "heuristic"
        assert "test_suggestions" not in data

    async def test_summary_rejects_empty_files(self, client: AsyncClient) -> None:
        """
        空变更文件列表应校验失败
        """
        response = await client.post(
            "/api/summary",
            json={"changedFiles": []},
        )
        assert response.status_code == 422
        body = response.json()
        assert body["code"] == 422
        assert "请求参数校验失败" in body["message"]
        assert body["data"] is None

    async def test_summary_accepts_knowledge_context(self, client: AsyncClient) -> None:
        """
        知识上下文按 camelCase 解析且不影响启发式结果
        """
        response = await client.post(
            "/api/summary",
            json={
                "changedFiles": ["src/views/login/index.vue"],
                "knowledgeContext": [
                    {
                        "chunkId": 3001,
                        "documentId": 2001,
                        "documentTitle": "登录模块说明",
                        "content": "登录失败时先校验账号状态。",
                        "score": 0.87,
                    }
                ],
            },
        )

        assert response.status_code == 200
        data = response.json()["data"]
        assert data["source"] == "heuristic"
        assert data["changedFiles"] == ["src/views/login/index.vue"]
