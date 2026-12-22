"""
风险评估接口测试

@Author ByDWL
"""

from httpx import AsyncClient


class TestRiskAssessment:
    """
    风险评估接口测试
    """

    async def test_accepts_camel_case_request(self, client: AsyncClient) -> None:
        """
        应接受 Java 侧 camelCase 请求
        """
        response = await client.post(
            "/api/risk-assessment",
            json={
                "changedFiles": ["src/main/java/com/dwl/service/UserService.java"],
                "changeDescription": "修改了用户登录逻辑",
            },
        )
        assert response.status_code == 200

        data = response.json()["data"]
        assert data["riskLevel"] in {"high", "medium", "low"}
        assert "risk_level" not in data
        assert data["source"] == "heuristic"

    async def test_accepts_snake_case_request(self, client: AsyncClient) -> None:
        """
        应兼容 v1 snake_case 请求
        """
        response = await client.post(
            "/api/risk-assessment",
            json={
                "changed_files": ["src/main/java/com/dwl/service/UserService.java"],
                "change_description": "修改了用户登录逻辑",
            },
        )
        assert response.status_code == 200
        assert response.json()["data"]["riskLevel"] in {"high", "medium", "low"}

    async def test_many_files_returns_high_risk(self, client: AsyncClient) -> None:
        """
        大量变更文件应返回高风险
        """
        files = [f"src/file_{i}.java" for i in range(15)]
        response = await client.post(
            "/api/risk-assessment",
            json={"changedFiles": files},
        )
        data = response.json()["data"]

        assert data["riskLevel"] == "high"
        assert data["riskFactors"]
        assert data["affectedAreas"]

    async def test_sensitive_module_returns_high_risk(self, client: AsyncClient) -> None:
        """
        敏感模块变更应返回高风险
        """
        response = await client.post(
            "/api/risk-assessment",
            json={"changedFiles": ["src/main/java/com/dwl/security/AuthFilter.java"]},
        )
        data = response.json()["data"]

        assert data["riskLevel"] == "high"
        assert any("敏感模块" in factor["factor"] for factor in data["riskFactors"])
