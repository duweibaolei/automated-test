"""
统一动作入口测试
覆盖动作目录查询、统一调度、入参校验、未知动作与资源不存在场景。

@Author ByDWL
"""

from httpx import AsyncClient


class TestActionCatalogApi:
    """
    动作目录接口测试
    """

    async def test_catalog_lists_all_modules(self, client: AsyncClient) -> None:
        """
        动作目录应返回全部模块与动作且字段为 camelCase
        """
        response = await client.get("/api/actions")

        assert response.status_code == 200
        data = response.json()["data"]
        modules = {item["module"]: item["actions"] for item in data["modules"]}
        assert set(modules) == {
            "risk",
            "summary",
            "root_cause",
            "case_generation",
            "knowledge",
            "memory",
            "agent",
            "health",
        }
        actions = {action["action"] for items in modules.values() for action in items}
        assert actions == {
            "risk.assess",
            "summary.generate",
            "root_cause.analyze",
            "case_generation.generate",
            "knowledge.prepare",
            "knowledge.search",
            "memory.embed",
            "memory.search",
            "agent.run",
            "agent.submit",
            "agent.get_run",
            "health.check",
        }
        first = modules["risk"][0]
        assert first["requestModel"] == "RiskAssessmentRequest"
        assert first["responseModel"] == "RiskAssessmentResult"
        assert "request_model" not in first


class TestActionDispatchApi:
    """
    统一动作调度接口测试
    """

    async def test_dispatch_health_check(self, client: AsyncClient) -> None:
        """
        统一入口应可调度健康检查并返回 camelCase 数据
        """
        response = await client.post("/api/actions", json={"action": "health.check", "payload": {}})

        assert response.status_code == 200
        body = response.json()
        assert body["code"] == 200
        assert "status" in body["data"]
        assert "llmMode" in body["data"]

    async def test_dispatch_risk_assess(self, client: AsyncClient) -> None:
        """
        统一入口应可调度风险评估并透传 camelCase 载荷
        """
        response = await client.post(
            "/api/actions",
            json={
                "action": "risk.assess",
                "payload": {
                    "changedFiles": ["src/main/java/com/dwl/service/UserService.java"],
                    "changeDescription": "修改登录逻辑",
                },
            },
        )

        assert response.status_code == 200
        body = response.json()
        assert body["code"] == 200
        assert "riskLevel" in body["data"]
        assert "source" in body["data"]

    async def test_dispatch_invalid_payload_returns_422(self, client: AsyncClient) -> None:
        """
        动作载荷校验失败应返回 422 与统一提示
        """
        response = await client.post("/api/actions", json={"action": "risk.assess", "payload": {}})

        assert response.status_code == 422
        body = response.json()
        assert body["code"] == 422
        assert "请求参数校验失败" in body["message"]
        assert "changedFiles" in body["message"] or "changed_files" in body["message"]

    async def test_dispatch_unknown_action_returns_404_code(self, client: AsyncClient) -> None:
        """
        未知动作应返回业务码 404 与中文提示
        """
        response = await client.post("/api/actions", json={"action": "risk.missing", "payload": {}})

        assert response.status_code == 200
        body = response.json()
        assert body["code"] == 404
        assert "未找到动作：risk.missing" in body["message"]

    async def test_dispatch_agent_get_run_missing_returns_404_code(self, client: AsyncClient) -> None:
        """
        统一入口查询不存在的运行记录应返回业务码 404
        """
        response = await client.post(
            "/api/actions",
            json={"action": "agent.get_run", "payload": {"runId": "missing-run"}},
        )

        assert response.status_code == 200
        body = response.json()
        assert body["code"] == 404
        assert body["message"] == "运行记录不存在"
