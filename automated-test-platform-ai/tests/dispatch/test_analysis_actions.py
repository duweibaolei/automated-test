"""
分析能力动作模块测试
验证每个动作只依赖自身能力服务并正确映射 camelCase 入参。

@Author ByDWL
"""

from pydantic import Field

from app.dispatch import ActionDescriptor, ActionDispatcher, ActionRegistry
from app.dispatch.modules.analysis import (
    build_case_generation_action,
    build_risk_assess_action,
    build_root_cause_action,
    build_summary_action,
)
from app.models.common.base import CamelModel


class _StubResult(CamelModel):
    """
    测试用结果模型
    """

    value: str = Field(default="ok", description="占位值")


class _RecordingRiskService:
    """
    记录调用参数的风险评估服务
    """

    def __init__(self) -> None:
        """
        初始化
        """
        self.calls: list[tuple[object, ...]] = []

    async def assess(self, *args: object) -> _StubResult:
        """
        记录参数并返回占位结果

        参数：
            args: 位置参数

        返回：
            _StubResult: 占位结果
        """
        self.calls.append(args)
        return _StubResult()


class _RecordingSummaryService:
    """
    记录调用参数的变更摘要服务
    """

    def __init__(self) -> None:
        """
        初始化
        """
        self.calls: list[tuple[object, ...]] = []

    async def generate(self, *args: object) -> _StubResult:
        """
        记录参数并返回占位结果

        参数：
            args: 位置参数

        返回：
            _StubResult: 占位结果
        """
        self.calls.append(args)
        return _StubResult()


class _RecordingRootCauseService:
    """
    记录调用参数的根因分析服务
    """

    def __init__(self) -> None:
        """
        初始化
        """
        self.calls: list[tuple[object, ...]] = []

    async def analyze(self, *args: object) -> _StubResult:
        """
        记录参数并返回占位结果

        参数：
            args: 位置参数

        返回：
            _StubResult: 占位结果
        """
        self.calls.append(args)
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


class TestAnalysisActions:
    """
    分析能力动作映射测试
    """

    async def test_risk_assess_maps_payload(self) -> None:
        """
        风险评估动作应透传变更文件、描述与上下文
        """
        service = _RecordingRiskService()

        await _dispatcher(build_risk_assess_action(service)).dispatch(
            "risk.assess",
            {"changedFiles": ["a.java"], "changeDescription": "改登录"},
        )

        assert service.calls == [(["a.java"], "改登录", [], [])]

    async def test_summary_maps_payload(self) -> None:
        """
        变更摘要动作应透传文件、差异与上下文
        """
        service = _RecordingSummaryService()

        await _dispatcher(build_summary_action(service)).dispatch(
            "summary.generate",
            {"changedFiles": ["a.java"], "diffContent": "+x"},
        )

        assert service.calls == [(["a.java"], "+x", [], [])]

    async def test_root_cause_maps_payload(self) -> None:
        """
        根因分析动作应透传用例名、错误信息与日志
        """
        service = _RecordingRootCauseService()

        await _dispatcher(build_root_cause_action(service)).dispatch(
            "root_cause.analyze",
            {"caseName": "登录", "errorMessage": "超时"},
        )

        assert service.calls == [("登录", "超时", "")]

    async def test_case_generation_maps_payload(self) -> None:
        """
        用例生成动作应透传页面地址、描述、需求与上下文
        """
        service = _RecordingSummaryService()

        await _dispatcher(build_case_generation_action(service)).dispatch(
            "case_generation.generate",
            {"pageUrl": "https://example.com", "pageDescription": "登录页", "requirement": "覆盖异常"},
        )

        assert service.calls == [("https://example.com", "登录页", "覆盖异常", [], [])]
