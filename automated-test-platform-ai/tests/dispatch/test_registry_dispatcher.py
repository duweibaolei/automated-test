"""
动作注册表与调度器测试

@Author ByDWL
"""

import pytest
from pydantic import Field

from app.dispatch import (
    ActionDescriptor,
    ActionDispatcher,
    ActionName,
    ActionPayloadError,
    ActionRegistry,
    UnknownActionError,
)
from app.models.common.base import CamelModel


class _EchoRequest(CamelModel):
    """
    回显请求
    """

    text: str = Field(..., min_length=1, description="待回显文本")


class _EchoResult(CamelModel):
    """
    回显结果
    """

    text: str = Field(..., description="回显文本")


class _StepClock:
    """
    固定步长时钟
    """

    def __init__(self) -> None:
        """
        初始化时钟
        """
        self._now = 0.0

    def __call__(self) -> float:
        """
        推进并返回当前时间

        返回：
            float: 当前秒数
        """
        self._now += 0.25
        return self._now


def _descriptor(action: ActionName) -> ActionDescriptor:
    """
    构造回显动作描述符

    参数：
        action: 动作名称

    返回：
        ActionDescriptor: 描述符
    """

    async def handle(request: object) -> _EchoResult:
        payload = _EchoRequest.model_validate(request)
        return _EchoResult(text=payload.text * 2)

    return ActionDescriptor(
        action=action,
        summary="回显动作",
        request_model=_EchoRequest,
        response_model=_EchoResult,
        handler=handle,
    )


class TestActionRegistry:
    """
    动作注册表测试
    """

    def test_duplicate_register_raises(self) -> None:
        """
        重复注册同名动作应报错
        """
        registry = ActionRegistry([_descriptor(ActionName.RISK_ASSESS)])

        with pytest.raises(ValueError, match="动作已注册"):
            registry.register(_descriptor(ActionName.RISK_ASSESS))

    def test_get_unknown_action_raises(self) -> None:
        """
        未注册或非法名称应抛出未知动作异常
        """
        registry = ActionRegistry()

        with pytest.raises(UnknownActionError, match=r"未找到动作：risk\.missing"):
            registry.get("risk.missing")
        with pytest.raises(UnknownActionError, match="未找到动作：非法名称"):
            registry.get("非法名称")

    def test_catalog_groups_by_module_sorted(self) -> None:
        """
        动作目录应按模块与动作名排序并输出 camelCase 字段
        """
        registry = ActionRegistry(
            [
                _descriptor(ActionName.KNOWLEDGE_SEARCH),
                _descriptor(ActionName.HEALTH_CHECK),
                _descriptor(ActionName.KNOWLEDGE_PREPARE),
            ]
        )

        catalog = registry.catalog()

        assert [module.module for module in catalog.modules] == ["health", "knowledge"]
        knowledge = catalog.modules[1]
        assert [item.action for item in knowledge.actions] == ["knowledge.prepare", "knowledge.search"]
        assert knowledge.actions[0].request_model == "_EchoRequest"
        assert knowledge.actions[0].response_model == "_EchoResult"
        dumped = catalog.model_dump(by_alias=True)
        assert dumped["modules"][1]["actions"][0]["requestModel"] == "_EchoRequest"


class TestActionDispatcher:
    """
    动作调度器测试
    """

    async def test_dispatch_validates_and_returns_result(self) -> None:
        """
        统一调度应按名称查表、校验载荷并返回结果
        """
        dispatcher = ActionDispatcher(
            ActionRegistry([_descriptor(ActionName.RISK_ASSESS)]),
            clock=_StepClock(),
        )

        result = await dispatcher.dispatch("risk.assess", {"text": "ab"})

        assert isinstance(result, _EchoResult)
        assert result.text == "abab"

    async def test_dispatch_model_uses_validated_request(self) -> None:
        """
        模型调度应直接使用调用方已校验的请求
        """
        dispatcher = ActionDispatcher(ActionRegistry([_descriptor(ActionName.SUMMARY_GENERATE)]))

        result = await dispatcher.dispatch_model(ActionName.SUMMARY_GENERATE, _EchoRequest(text="x"))

        assert isinstance(result, _EchoResult)
        assert result.text == "xx"

    async def test_dispatch_invalid_payload_raises(self) -> None:
        """
        载荷校验失败应抛出统一调度异常并保留字段路径
        """
        dispatcher = ActionDispatcher(ActionRegistry([_descriptor(ActionName.RISK_ASSESS)]))

        with pytest.raises(ActionPayloadError) as exc_info:
            await dispatcher.dispatch("risk.assess", {})

        assert exc_info.value.action == "risk.assess"
        assert "请求参数校验失败" in exc_info.value.message
        assert "text" in exc_info.value.message
        assert exc_info.value.errors

    async def test_dispatch_unknown_action_raises(self) -> None:
        """
        未注册动作不应进入任何处理器
        """
        dispatcher = ActionDispatcher(ActionRegistry())

        with pytest.raises(UnknownActionError, match=r"未找到动作：risk\.missing"):
            await dispatcher.dispatch("risk.missing", {})
