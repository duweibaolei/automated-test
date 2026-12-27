"""
Agent 编排接口测试

@Author ByDWL
"""

import pytest
from httpx import AsyncClient

from app.agents.contracts.enums.run_status import RunStatus
from app.agents.contracts.input.request import AgentRunRequest
from app.agents.contracts.output.result import AgentRunAccepted, AgentRunResult
from app.api.agent import agent_router
from app.dispatch import ActionDispatcher, ActionRegistry
from app.dispatch.modules.agent import (
    build_agent_get_run_action,
    build_agent_run_action,
    build_agent_submit_action,
)


class _FakeMasterAgent:
    """
    假总 Agent
    """

    async def run(self, request: AgentRunRequest) -> AgentRunResult:
        return AgentRunResult(run_id=request.run_id or "run_sync", status=RunStatus.SUCCESS, summary="ok")

    async def submit(self, request: AgentRunRequest) -> AgentRunAccepted:
        return AgentRunAccepted(run_id=request.run_id or "run_async", status=RunStatus.RUNNING)

    async def get_run(self, run_id: str) -> AgentRunResult | None:
        if run_id == "missing":
            return None
        return AgentRunResult(run_id=run_id, status=RunStatus.SUCCESS, summary="ok")


@pytest.fixture(autouse=True)
def _patch_master(monkeypatch: pytest.MonkeyPatch) -> None:
    """
    替换路由中的统一调度器

    参数：
        monkeypatch: pytest 补丁工具
    """
    fake = _FakeMasterAgent()
    dispatcher = ActionDispatcher(
        ActionRegistry(
            [
                build_agent_run_action(fake),
                build_agent_submit_action(fake),
                build_agent_get_run_action(fake),
            ]
        )
    )
    monkeypatch.setattr(agent_router, "get_action_dispatcher", lambda: dispatcher)


class TestAgentRunApi:
    """
    Agent 编排接口测试
    """

    async def test_run_accepts_camel_case(self, client: AsyncClient) -> None:
        """
        同步编排接受 camelCase 并返回 camelCase
        """
        response = await client.post(
            "/api/agent/run",
            json={
                "runId": "run_sync",
                "sessionId": "s1",
                "text": "分析风险",
                "changedFiles": ["a.java"],
            },
        )

        assert response.status_code == 200
        data = response.json()["data"]
        assert data["runId"] == "run_sync"
        assert data["status"] == "success"
        assert "run_id" not in data

    async def test_submit_returns_accepted(self, client: AsyncClient) -> None:
        """
        异步编排返回 running
        """
        response = await client.post(
            "/api/agent/runs",
            json={"runId": "run_async", "sessionId": "s1", "changedFiles": ["a.java"]},
        )

        assert response.status_code == 200
        data = response.json()["data"]
        assert data["runId"] == "run_async"
        assert data["status"] == "running"

    async def test_get_returns_result(self, client: AsyncClient) -> None:
        """
        轮询返回运行结果
        """
        response = await client.get("/api/agent/runs/run_1")

        assert response.status_code == 200
        assert response.json()["data"]["runId"] == "run_1"

    async def test_get_missing_returns_404(self, client: AsyncClient) -> None:
        """
        不存在的 runId 返回业务码 404
        """
        response = await client.get("/api/agent/runs/missing")

        assert response.status_code == 200
        assert response.json()["code"] == 404
