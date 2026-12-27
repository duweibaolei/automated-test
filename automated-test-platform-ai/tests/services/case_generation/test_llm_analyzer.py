"""
用例生成 LLM 分析器测试

@Author ByDWL
"""

import httpx
import pytest
import respx

from app.clients.exceptions import LLMCallError
from app.clients.llm import LLMClient, LLMRequestBuilder, LLMResponseParser, LLMRetryPolicy
from app.core.config import get_settings
from app.models.enums.analysis.result_source import ResultSource
from app.models.enums.llm.llm_status import LLMStatus
from app.services.case_generation.llm_analyzer import CaseGenerationLLMAnalyzer
from app.services.case_generation.rule_analyzer import CaseGenerationRuleAnalyzer
from app.services.case_generation.service import CaseGenerationService
from app.services.llm_fallback import LLMFallbackExecutor

LLM_URL = "https://llm.test/v1/chat/completions"


def _prepare_llm(monkeypatch: pytest.MonkeyPatch) -> LLMClient:
    """
    启用测试用 LLM 并构造客户端

    参数：
        monkeypatch: pytest 环境变量补丁工具

    返回：
        LLMClient: LLM 客户端
    """
    monkeypatch.setenv("LLM_ENABLED", "true")
    monkeypatch.setenv("LLM_BASE_URL", "https://llm.test/v1")
    monkeypatch.setenv("LLM_MODEL", "test-model")
    monkeypatch.setenv("LLM_API_KEY", "test-key")
    monkeypatch.setenv("LLM_MOCK", "false")
    monkeypatch.setenv("LLM_RETRY_TIMES", "0")
    monkeypatch.setenv("LLM_STRICT_ENABLED", "false")
    get_settings.cache_clear()
    settings = get_settings()
    return LLMClient(
        settings,
        LLMRequestBuilder(settings),
        LLMResponseParser(),
        LLMRetryPolicy(settings.LLM_RETRY_TIMES),
    )


class TestCaseGenerationLLMAnalyzer:
    """
    用例生成 LLM 分析器测试
    """

    @respx.mock
    async def test_extracts_json_after_trailing_text(self, monkeypatch: pytest.MonkeyPatch) -> None:
        """
        返回内容在 JSON 后带含花括号说明时仍应解析成功
        """
        client = _prepare_llm(monkeypatch)
        content = (
            '{"test_cases": [{"name": "页面加载验证", '
            '"steps": [{"action": "navigate", "target": "/home/attendance", "value": ""}], '
            '"assertions": ["页面可正常打开"]}]}\n备注：{仅供参考}'
        )
        respx.post(LLM_URL).mock(
            return_value=httpx.Response(
                200,
                json={"choices": [{"message": {"content": content}, "finish_reason": "stop"}]},
            )
        )

        result = await CaseGenerationLLMAnalyzer(client).generate(
            "/home/attendance", "变更影响页面：/home/attendance", "回归验证"
        )

        assert result is not None
        assert result.page_url == "/home/attendance"
        assert result.source == ResultSource.LLM
        assert result.test_cases[0].name == "页面加载验证"

    @respx.mock
    async def test_accepts_top_level_case_array_and_null_value(self, monkeypatch: pytest.MonkeyPatch) -> None:
        """
        模型直接返回用例数组且步骤值为 null 时应归一化并解析成功
        """
        client = _prepare_llm(monkeypatch)
        content = (
            '[{"name": "任务列表加载验证", '
            '"steps": [{"action": "navigate", "target": "/home", "value": null}], '
            '"assertions": ["页面加载成功"]}]'
        )
        respx.post(LLM_URL).mock(
            return_value=httpx.Response(
                200,
                json={"choices": [{"message": {"content": content}, "finish_reason": "stop"}]},
            )
        )

        result = await CaseGenerationLLMAnalyzer(client).generate("/home", "变更影响页面：/home", "回归验证")

        assert result is not None
        assert result.source == ResultSource.LLM
        assert result.test_cases[0].name == "任务列表加载验证"
        assert result.test_cases[0].steps[0].value == ""

    @respx.mock
    async def test_accepts_single_case_object(self, monkeypatch: pytest.MonkeyPatch) -> None:
        """
        模型直接返回单个用例对象时应包装为用例列表
        """
        client = _prepare_llm(monkeypatch)
        content = (
            '{"name": "项目页面加载验证", '
            '"steps": [{"action": "navigate", "target": "/home/project", "value": ""}], '
            '"assertions": ["页面加载成功"]}'
        )
        respx.post(LLM_URL).mock(
            return_value=httpx.Response(
                200,
                json={"choices": [{"message": {"content": content}, "finish_reason": "stop"}]},
            )
        )

        result = await CaseGenerationLLMAnalyzer(client).generate("/home/project", "变更影响页面：/home/project", "回归")

        assert result is not None
        assert result.source == ResultSource.LLM
        assert result.test_cases[0].name == "项目页面加载验证"

    @respx.mock
    async def test_truncated_output_raises_invalid_output(self, monkeypatch: pytest.MonkeyPatch) -> None:
        """
        输出被 max_tokens 截断时应抛出输出不可用异常
        """
        client = _prepare_llm(monkeypatch)
        respx.post(LLM_URL).mock(
            return_value=httpx.Response(
                200,
                json={"choices": [{"message": {"content": '{"test_cases": ['}, "finish_reason": "length"}]},
            )
        )

        with pytest.raises(LLMCallError) as exc_info:
            await CaseGenerationLLMAnalyzer(client).generate("/home/attendance", "变更影响页面：/home/attendance", "回归")

        assert exc_info.value.status == LLMStatus.INVALID_OUTPUT
        assert "max_tokens" in exc_info.value.message

    @respx.mock
    async def test_reraises_truncated_output_and_falls_back_to_rules(
        self, monkeypatch: pytest.MonkeyPatch
    ) -> None:
        """
        截断输出在非严格模式下应回落规则并保留不可用原因
        """
        client = _prepare_llm(monkeypatch)
        respx.post(LLM_URL).mock(
            return_value=httpx.Response(
                200,
                json={"choices": [{"message": {"content": '{"test_cases": ['}, "finish_reason": "length"}]},
            )
        )
        settings = get_settings()
        service = CaseGenerationService(
            CaseGenerationLLMAnalyzer(client),
            CaseGenerationRuleAnalyzer(),
            LLMFallbackExecutor(settings),
        )

        result = await service.generate("/home/attendance", "变更影响页面：/home/attendance", "回归验证")

        assert result.source == ResultSource.HEURISTIC
        assert result.llm_status == LLMStatus.INVALID_OUTPUT
        assert [case.name for case in result.test_cases] == [
            "页面加载验证",
            "主流程与业务分支验证",
            "参数边界条件验证",
            "异常处理路径验证",
        ]
