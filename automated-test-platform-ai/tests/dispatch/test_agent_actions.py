"""
Agent 与系统动作模块测试

@Author ByDWL
"""

import pytest
from pydantic import Field

from app.dispatch import ActionDescriptor, ActionDispatcher, ActionRegistry
from app.dispatch.errors import ActionResourceNotFoundError
from app.dispatch.modules.agent import (
    build_agent_get_run_action,
    build_agent_run_action,
    build_agent_submit_action,
    build_health_check_action,
)
from app.models.common.base import CamelModel


class _StubResult(CamelModel):
    """
    测试用结果模型
    """

    value: str = Field(default="ok", description="占位值")


class _RecordingMasterAgent:
    """
    记录调用参数的总 Agent
    """

    def __init__(self) -> None:
        """
        初始化
        """
        self.run_requests: list[object] = []
        self.submit_requests: list[object] = []
        self.run_ids: list[str] = []

    async def run(self, request: object) -> _StubResult:
        """
        记录同步编排请求

        参数：
            request: 编排请求

        返回：
            _StubResult: 占位结果
        """
        self.run_requests.append(request)
        return _StubResult()

    async def submit(self, request: object) -> _StubResult:
        """
        记录异步编排请求

        参数：
            request: 编排请求

        返回：
            _StubResult: 占位结果
        """
        self.submit_requests.append(request)
        return _StubResult()

    async def get_run(self, run_id: str) -> _StubResult | None:
        """
        记录查询的运行 ID

        参数：
            run_id: 运行 ID

        返回：
            _StubResult | None: 查询结果
        """
        self.run_ids.append(run_id)
        if run_id == "missing":
            return None
        return _StubResult()


class _RecordingHealthService:
    """
    记录调用次数的健康检查服务
    """

    def __init__(self) -> None:
        """
        初始化
        """
        self.calls = 0

    def get_health(self) -> _StubResult:
        """
        返回占位结果

        返回：
            _StubResult: 占位结果
        """
        self.calls += 1
        return _StubResult()


def _dispatcher(descriptor: ActionDescriptor) -> ActionDispatcher:
    """
    构造仅注册单个动作的调度器

    参数：
        descriptor: 动作描述符

    返回：
        ActionDispatcher: 调度器
    """
    return ActionDispatcher(ActionRegistry([descriptor]))


class TestAgentActions:
    """
    Agent 动作测试
    """

    async def test_run_maps_camel_case_request(self) -> None:
        """
        同步编排动作应把载荷转为编排请求模型
        """
        master = _RecordingMasterAgent()

        await _dispatcher(build_agent_run_action(master)).dispatch(
            "agent.run",
            {"runId": "run_1", "sessionId": "s1", "text": "分析风险"},
        )

        request = master.run_requests[0]
        assert request.run_id == "run_1"
        assert request.session_id == "s1"
        assert request.text == "分析风险"

    async def test_submit_maps_request(self) -> None:
        """
        异步编排动作应把载荷转为编排请求模型
        """
        master = _RecordingMasterAgent()

        await _dispatcher(build_agent_submit_action(master)).dispatch(
            "agent.submit",
            {"runId": "run_2", "sessionId": "s2"},
        )

        assert master.submit_requests[0].run_id == "run_2"

    async def test_get_run_missing_raises_resource_not_found(self) -> None:
        """
        运行记录不存在时应抛出资源不存在异常
        """
        master = _RecordingMasterAgent()

        with pytest.raises(ActionResourceNotFoundError, match="运行记录不存在"):
            await _dispatcher(build_agent_get_run_action(master)).dispatch(
                "agent.get_run",
                {"runId": "missing"},
            )
        assert master.run_ids == ["missing"]

    async def test_get_run_returns_result(self) -> None:
        """
        运行记录存在时应返回运行结果
        """
        master = _RecordingMasterAgent()

        result = await _dispatcher(build_agent_get_run_action(master)).dispatch(
            "agent.get_run",
            {"runId": "run_3"},
        )

        assert isinstance(result, _StubResult)
        assert master.run_ids == ["run_3"]


class TestHealthAction:
    """
    健康检查动作测试
    """

    async def test_health_check_accepts_empty_payload(self) -> None:
        """
        健康检查动作应接受空载荷并调用健康检查服务
        """
        service = _RecordingHealthService()

        result = await _dispatcher(build_health_check_action(service)).dispatch("health.check", {})

        assert isinstance(result, _StubResult)
        assert service.calls == 1
