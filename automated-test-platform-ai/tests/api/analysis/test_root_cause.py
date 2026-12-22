"""
根因分析接口测试

@Author ByDWL
"""

from httpx import AsyncClient


class TestRootCause:
    """
    根因分析接口测试
    """

    async def test_root_cause_returns_camel_case_fields(self, client: AsyncClient) -> None:
        """
        根因接口应返回 camelCase 字段
        """
        response = await client.post(
            "/api/root-cause",
            json={
                "caseName": "用户登录验证",
                "errorMessage": "Timeout waiting for selector #login",
                "executionLog": "step 1 navigate ... step 2 click ... timeout",
            },
        )
        assert response.status_code == 200

        data = response.json()["data"]
        assert data["caseName"] == "用户登录验证"
        assert data["rootCause"]
        assert 0.0 <= data["confidence"] <= 1.0
        assert data["suggestions"]
        assert data["source"] == "heuristic"
        assert "root_cause" not in data

    async def test_timeout_error_maps_to_timeout_cause(self, client: AsyncClient) -> None:
        """
        超时错误应映射为超时根因
        """
        response = await client.post(
            "/api/root-cause",
            json={"caseName": "登录", "errorMessage": "request timeout"},
        )
        data = response.json()["data"]

        assert "超时" in data["rootCause"]
        assert data["confidence"] >= 0.5
