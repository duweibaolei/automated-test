"""
LLM 失败路径组合测试
把真实重试与响应解析结果接到全局异常处理器，验证「重试后仍超时」「响应非 JSON」
「业务码错误」三类失败最终返回的 R 结构与业务码，避免只断言状态码。

@Author ByDWL
"""

import json

import httpx
import pytest
import respx
from fastapi import Request

from app.api.infrastructure.exception_handlers import handle_llm_call_error
from app.clients.exceptions import LLMCallError
from app.clients.llm import LLMClient, LLMRequestBuilder, LLMResponseParser, LLMRetryPolicy
from app.core.config import get_settings
from app.models.enums.llm.llm_status import LLMStatus
from app.models.enums.system.error_code import ErrorCode
from app.services.risk.llm_analyzer import RiskLLMAnalyzer

LLM_URL = "https://llm.test/v1/chat/completions"


def _request() -> Request:
    """
    构造异常处理器所需的最小请求对象

    返回：
        Request: 请求对象
    """
    return Request(
        {
            "type": "http",
            "method": "POST",
            "path": "/api/risk-assessment",
            "headers": [],
            "query_string": b"",
        }
    )


def _enable_llm(monkeypatch: pytest.MonkeyPatch, retry_times: int = 1) -> None:
    """
    启用测试用 LLM 配置

    参数：
        monkeypatch: 测试环境变量补丁
        retry_times: 重试次数
    """
    monkeypatch.setenv("LLM_ENABLED", "true")
    monkeypatch.setenv("LLM_BASE_URL", "https://llm.test/v1")
    monkeypatch.setenv("LLM_MODEL", "test-model")
    monkeypatch.setenv("LLM_API_KEY", "test-key")
    monkeypatch.setenv("LLM_MOCK", "false")
    monkeypatch.setenv("LLM_RETRY_TIMES", str(retry_times))
    monkeypatch.setenv("LLM_TIMEOUT", "20")
    monkeypatch.setenv("AGENT_TASK_TIMEOUT_SECONDS", "30")
    monkeypatch.setenv("AGENT_TOTAL_TIMEOUT_SECONDS", "50")
    monkeypatch.setenv("JAVA_READ_TIMEOUT_SECONDS", "60")
    get_settings.cache_clear()


def _analyzer() -> RiskLLMAnalyzer:
    """
    按当前配置装配风险评估分析器

    返回：
        RiskLLMAnalyzer: LLM 风险评估分析器
    """
    settings = get_settings()
    client = LLMClient(
        settings,
        LLMRequestBuilder(settings),
        LLMResponseParser(),
        LLMRetryPolicy(settings.LLM_RETRY_TIMES),
    )
    return RiskLLMAnalyzer(client)


def _body(response: object) -> dict[str, object]:
    """
    解析处理器返回的响应体

    参数：
        response: JSONResponse 实例

    返回：
        dict[str, object]: 响应体
    """
    raw = getattr(response, "body", b"{}")
    return json.loads(raw)


class TestLLMFailurePaths:
    """
    LLM 失败路径组合测试
    """

    @respx.mock
    async def test_retry_then_timeout_maps_to_timeout_code(
        self,
        monkeypatch: pytest.MonkeyPatch,
    ) -> None:
        """
        重试后仍超时应抛超时异常并映射为 5003
        """
        _enable_llm(monkeypatch, retry_times=1)
        route = respx.post(LLM_URL).mock(
            side_effect=[httpx.ReadTimeout("t1"), httpx.ReadTimeout("t2")]
        )

        with pytest.raises(LLMCallError) as exc_info:
            await _analyzer().analyze(["src/UserService.java"], "调整登录校验")

        assert exc_info.value.status == LLMStatus.TIMEOUT
        assert route.call_count == 2
        response = await handle_llm_call_error(_request(), exc_info.value)
        body = _body(response)
        assert response.status_code == 200
        assert body["code"] == int(ErrorCode.LLM_TIMEOUT)
        assert body["data"] is None

    @respx.mock
    async def test_non_json_response_maps_to_call_failed(
        self,
        monkeypatch: pytest.MonkeyPatch,
    ) -> None:
        """
        非 JSON 响应应映射为 5004 且不泄露响应原文
        """
        _enable_llm(monkeypatch, retry_times=0)
        respx.post(LLM_URL).mock(return_value=httpx.Response(200, text="不是 JSON"))

        with pytest.raises(LLMCallError) as exc_info:
            await _analyzer().analyze(["src/UserService.java"], "调整登录校验")

        assert exc_info.value.status == LLMStatus.INVALID_RESPONSE
        response = await handle_llm_call_error(_request(), exc_info.value)
        body = _body(response)
        assert body["code"] == int(ErrorCode.LLM_CALL_FAILED)
        assert "不是 JSON" not in str(body["message"])

    @respx.mock
    async def test_business_code_error_maps_to_call_failed(
        self,
        monkeypatch: pytest.MonkeyPatch,
    ) -> None:
        """
        HTTP 200 携带业务错误码应映射为 5004
        """
        _enable_llm(monkeypatch, retry_times=0)
        respx.post(LLM_URL).mock(
            return_value=httpx.Response(200, json={"code": 40001, "message": "quota exceeded"})
        )

        with pytest.raises(LLMCallError) as exc_info:
            await _analyzer().analyze(["src/UserService.java"], "调整登录校验")

        assert exc_info.value.status == LLMStatus.BUSINESS_ERROR
        response = await handle_llm_call_error(_request(), exc_info.value)
        body = _body(response)
        assert body["code"] == int(ErrorCode.LLM_CALL_FAILED)
