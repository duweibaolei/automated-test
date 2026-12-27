"""
LLM HTTP 客户端测试

@Author ByDWL
"""

import json

import httpx
import pytest
import respx

from app.clients.exceptions import LLMCallError
from app.clients.llm import LLMClient, LLMRequestBuilder, LLMResponseParser, LLMRetryPolicy
from app.core.config import Settings, get_settings
from app.core.dependency_state import LLM_DEPENDENCY, DependencyState
from app.models.enums.llm.llm_status import LLMStatus

LLM_URL = "https://llm.test/v1/chat/completions"


def _client() -> LLMClient:
    """
    按当前配置装配 LLM 客户端

    返回：
        LLMClient: LLM 客户端
    """
    settings = get_settings()
    return LLMClient(
        settings,
        LLMRequestBuilder(settings),
        LLMResponseParser(),
        LLMRetryPolicy(settings.LLM_RETRY_TIMES),
    )


def _enable_llm(
    monkeypatch: pytest.MonkeyPatch,
    *,
    api_key: str = "test-key",
    retry_times: int = 0,
    strict: bool = False,
) -> None:
    """
    启用测试用 LLM 配置

    参数：
        monkeypatch: pytest 环境变量补丁工具
        api_key: 测试密钥
        retry_times: 重试次数
        strict: 是否严格模式
    """
    monkeypatch.setenv("LLM_ENABLED", "true")
    monkeypatch.setenv("LLM_BASE_URL", "https://llm.test/v1")
    monkeypatch.setenv("LLM_MODEL", "test-model")
    monkeypatch.setenv("LLM_API_KEY", api_key)
    monkeypatch.setenv("LLM_MOCK", "false")
    monkeypatch.setenv("LLM_RETRY_TIMES", str(retry_times))
    monkeypatch.setenv("LLM_STRICT_ENABLED", str(strict).lower())
    monkeypatch.setenv("LLM_TIMEOUT", "20")
    monkeypatch.delenv("LLM_ENABLE_THINKING", raising=False)
    monkeypatch.setenv("AGENT_TASK_TIMEOUT_SECONDS", "30")
    monkeypatch.setenv("AGENT_TOTAL_TIMEOUT_SECONDS", "50")
    monkeypatch.setenv("JAVA_READ_TIMEOUT_SECONDS", "60")
    get_settings.cache_clear()


def _chat_response(content: str = "hello from llm") -> httpx.Response:
    """
    构造 OpenAI 兼容成功响应

    参数：
        content: 返回文本

    返回：
        httpx.Response: 响应对象
    """
    return httpx.Response(200, json={"choices": [{"message": {"content": content}}]})


class TestLLMClient:
    """
    LLM HTTP 客户端测试
    """

    async def test_returns_none_when_not_configured(self, monkeypatch: pytest.MonkeyPatch) -> None:
        """
        未启用时应返回 None
        """
        monkeypatch.setenv("LLM_ENABLED", "false")
        monkeypatch.setenv("LLM_MOCK", "true")
        get_settings.cache_clear()

        assert await _client().generate("hello") is None

    @respx.mock
    async def test_returns_content_from_openai_response(self, monkeypatch: pytest.MonkeyPatch) -> None:
        """
        应返回 OpenAI 兼容响应中的文本
        """
        _enable_llm(monkeypatch)
        route = respx.post(LLM_URL).mock(return_value=_chat_response())

        result = await _client().generate("prompt", "system")

        assert result == "hello from llm"
        assert route.called

    @respx.mock
    async def test_sends_bearer_header_when_key_configured(self, monkeypatch: pytest.MonkeyPatch) -> None:
        """
        配置密钥时应发送 Bearer 头
        """
        _enable_llm(monkeypatch)
        route = respx.post(LLM_URL).mock(return_value=_chat_response())

        await _client().generate("prompt")

        assert route.calls[0].request.headers["Authorization"] == "Bearer test-key"

    @respx.mock
    async def test_sends_enable_thinking_when_configured(self, monkeypatch: pytest.MonkeyPatch) -> None:
        """
        配置思考模式开关时应在请求体中下发 enable_thinking
        """
        _enable_llm(monkeypatch)
        monkeypatch.setenv("LLM_ENABLE_THINKING", "false")
        get_settings.cache_clear()
        route = respx.post(LLM_URL).mock(return_value=_chat_response())

        await _client().generate("prompt")

        payload = json.loads(route.calls[0].request.content)
        assert payload["enable_thinking"] is False

    @respx.mock
    async def test_omits_enable_thinking_when_not_configured(self, monkeypatch: pytest.MonkeyPatch) -> None:
        """
        未配置思考模式开关时不应发送 enable_thinking
        """
        _enable_llm(monkeypatch)
        monkeypatch.setattr(Settings, "model_config", {**Settings.model_config, "env_file": None})
        get_settings.cache_clear()
        route = respx.post(LLM_URL).mock(return_value=_chat_response())

        await _client().generate("prompt")

        payload = json.loads(route.calls[0].request.content)
        assert "enable_thinking" not in payload

    @respx.mock
    async def test_omits_authorization_header_when_key_empty(self, monkeypatch: pytest.MonkeyPatch) -> None:
        """
        空密钥时不应发送 Authorization 头
        """
        _enable_llm(monkeypatch, api_key="")
        route = respx.post(LLM_URL).mock(return_value=_chat_response())

        result = await _client().generate("prompt")

        assert result == "hello from llm"
        assert "authorization" not in route.calls[0].request.headers

    @respx.mock
    async def test_business_error_code_in_http_200_raises(self, monkeypatch: pytest.MonkeyPatch) -> None:
        """
        HTTP 200 + 业务错误码应视为失败
        """
        _enable_llm(monkeypatch)
        respx.post(LLM_URL).mock(return_value=httpx.Response(200, json={"code": 40001, "message": "quota exceeded"}))

        with pytest.raises(LLMCallError) as exc_info:
            await _client().generate("prompt")

        assert exc_info.value.status == LLMStatus.BUSINESS_ERROR
        assert exc_info.value.http_status == 200
        assert exc_info.value.provider_code == "40001"

    @respx.mock
    async def test_success_false_in_http_200_raises(self, monkeypatch: pytest.MonkeyPatch) -> None:
        """
        HTTP 200 + success=false 应视为失败
        """
        _enable_llm(monkeypatch)
        respx.post(LLM_URL).mock(return_value=httpx.Response(200, json={"success": False, "code": 1}))

        with pytest.raises(LLMCallError) as exc_info:
            await _client().generate("prompt")

        assert exc_info.value.status == LLMStatus.BUSINESS_ERROR

    @respx.mock
    async def test_http_error_raises(self, monkeypatch: pytest.MonkeyPatch) -> None:
        """
        HTTP 错误应抛出异常
        """
        _enable_llm(monkeypatch)
        route = respx.post(LLM_URL).mock(return_value=httpx.Response(400, json={"error": "bad request"}))

        with pytest.raises(LLMCallError) as exc_info:
            await _client().generate("prompt")

        assert exc_info.value.status == LLMStatus.HTTP_ERROR
        assert exc_info.value.http_status == 400
        assert route.call_count == 1

    @respx.mock
    async def test_timeout_retries_then_succeeds(self, monkeypatch: pytest.MonkeyPatch) -> None:
        """
        超时后按配置重试并成功
        """
        _enable_llm(monkeypatch, retry_times=1)
        route = respx.post(LLM_URL).mock(side_effect=[httpx.ReadTimeout("timeout"), _chat_response("recovered")])

        result = await _client().generate("prompt")

        assert result == "recovered"
        assert route.call_count == 2

    @respx.mock
    async def test_timeout_exhausted_raises(self, monkeypatch: pytest.MonkeyPatch) -> None:
        """
        重试耗尽后应抛出超时异常
        """
        _enable_llm(monkeypatch, retry_times=1)
        route = respx.post(LLM_URL).mock(side_effect=[httpx.ReadTimeout("t1"), httpx.ReadTimeout("t2")])

        with pytest.raises(LLMCallError) as exc_info:
            await _client().generate("prompt")

        assert exc_info.value.status == LLMStatus.TIMEOUT
        assert route.call_count == 2

    @respx.mock
    async def test_retryable_http_status_is_retried(self, monkeypatch: pytest.MonkeyPatch) -> None:
        """
        429/5xx 应重试
        """
        _enable_llm(monkeypatch, retry_times=1)
        route = respx.post(LLM_URL).mock(
            side_effect=[httpx.Response(503, json={"error": "busy"}), _chat_response("ok")]
        )

        result = await _client().generate("prompt")

        assert result == "ok"
        assert route.call_count == 2

    @respx.mock
    async def test_missing_content_raises(self, monkeypatch: pytest.MonkeyPatch) -> None:
        """
        响应缺少内容应抛出结构异常
        """
        _enable_llm(monkeypatch)
        respx.post(LLM_URL).mock(return_value=httpx.Response(200, json={"choices": [{"message": {}}]}))

        with pytest.raises(LLMCallError) as exc_info:
            await _client().generate("prompt", "system")

        assert exc_info.value.status == LLMStatus.INVALID_RESPONSE

    @respx.mock
    async def test_empty_content_raises_invalid_output(self, monkeypatch: pytest.MonkeyPatch) -> None:
        """
        空内容应视为模型输出不可用
        """
        _enable_llm(monkeypatch)
        respx.post(LLM_URL).mock(return_value=_chat_response("   "))

        with pytest.raises(LLMCallError) as exc_info:
            await _client().generate("prompt")

        assert exc_info.value.status == LLMStatus.INVALID_OUTPUT
        assert exc_info.value.message == "LLM 返回内容为空"

    @respx.mock
    async def test_finish_reason_length_raises_invalid_output(self, monkeypatch: pytest.MonkeyPatch) -> None:
        """
        输出达到 max_tokens 上限被截断时应视为模型输出不可用
        """
        _enable_llm(monkeypatch)
        response = httpx.Response(
            200,
            json={"choices": [{"message": {"content": '{"test_cases": ['}, "finish_reason": "length"}]},
        )
        respx.post(LLM_URL).mock(return_value=response)

        with pytest.raises(LLMCallError) as exc_info:
            await _client().generate("prompt")

        assert exc_info.value.status == LLMStatus.INVALID_OUTPUT
        assert "max_tokens" in exc_info.value.message

    @respx.mock
    async def test_records_recent_failure_and_success(self, monkeypatch: pytest.MonkeyPatch) -> None:
        """
        失败记录到依赖状态，随后成功会清除该记录
        """
        _enable_llm(monkeypatch)
        respx.post(LLM_URL).mock(return_value=httpx.Response(503, json={"error": "busy"}))
        state = DependencyState()
        settings = get_settings()
        client = LLMClient(
            settings,
            LLMRequestBuilder(settings),
            LLMResponseParser(),
            LLMRetryPolicy(settings.LLM_RETRY_TIMES),
            state,
        )

        with pytest.raises(LLMCallError):
            await client.generate("prompt")
        assert state.failure(LLM_DEPENDENCY)

        respx.post(LLM_URL).mock(return_value=_chat_response("ok"))
        assert await client.generate("prompt") == "ok"
        assert state.failure(LLM_DEPENDENCY) is None
