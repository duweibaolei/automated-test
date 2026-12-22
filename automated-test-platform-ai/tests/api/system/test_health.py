"""
健康检查接口测试

@Author ByDWL
"""

from httpx import AsyncClient


class TestHealthCheck:
    """
    健康检查接口测试
    """

    async def test_health_check_returns_success(self, client: AsyncClient) -> None:
        """
        健康检查应返回成功
        """
        response = await client.get("/api/health")
        assert response.status_code == 200

        data = response.json()
        assert data["code"] == 200
        assert data["message"] == "操作成功"
        assert data["data"]["status"] == "UP"
        assert data["data"]["reasons"] == []

    async def test_health_check_reports_camel_case_fields(self, client: AsyncClient) -> None:
        """
        健康检查应返回 camelCase 字段
        """
        response = await client.get("/api/health")
        payload = response.json()["data"]

        assert "llmMode" in payload
        assert payload["llmMode"] == "mock"
        assert "llm_mode" not in payload
        assert payload["version"]

    async def test_health_check_has_timestamp(self, client: AsyncClient) -> None:
        """
        健康检查应包含时间戳
        """
        data = (await client.get("/api/health")).json()
        assert isinstance(data["timestamp"], int)
        assert data["timestamp"] > 0
