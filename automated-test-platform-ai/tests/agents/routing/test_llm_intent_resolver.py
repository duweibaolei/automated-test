"""
LLM 意图识别测试
<p>
用假 LLM 客户端验证解析、过滤、去重与各类失败兜底路径。
</p>

@Author ByDWL
"""

from app.agents.contracts.context import AgentContext
from app.agents.contracts.enums.agent_type import AgentType
from app.agents.contracts.input.request import AgentRunRequest
from app.agents.routing.llm_intent_resolver import LlmIntentResolver


class _FakeLLM:
    """
    假 LLM 客户端
    """

    def __init__(self, response: str | None = None, error: Exception | None = None) -> None:
        self._response = response
        self._error = error
        self.prompts: list[str] = []

    async def generate(self, prompt: str, system_prompt: str | None = None) -> str | None:
        self.prompts.append(prompt)
        if self._error is not None:
            raise self._error
        return self._response


def _resolver(llm: _FakeLLM) -> LlmIntentResolver:
    """
    构造待测识别器

    参数：
        llm: 假 LLM 客户端

    返回：
        LlmIntentResolver: 待测识别器
    """
    return LlmIntentResolver(llm)  # type: ignore[arg-type]


class TestLlmIntentResolver:
    """
    LLM 意图识别测试
    """

    async def test_parses_valid_json(self) -> None:
        """
        合法 JSON 输出应解析为意图列表
        """
        llm = _FakeLLM('{"intents": ["root_cause", "risk_analysis"], "reason": "测试失败"}')

        result = await _resolver(llm).resolve(
            AgentRunRequest(text="登录失败帮我看看原因和风险"), AgentContext()
        )

        assert result.intents == [AgentType.ROOT_CAUSE, AgentType.RISK_ANALYSIS]
        assert result.explicit is False
        assert result.reason == "llm-match"

    async def test_filters_invalid_types_and_deduplicates(self) -> None:
        """
        非法能力名被过滤，重复项去重
        """
        llm = _FakeLLM('{"intents": ["risk_analysis", "unknown", "risk_analysis"]}')

        result = await _resolver(llm).resolve(AgentRunRequest(text="风险"), AgentContext())

        assert result.intents == [AgentType.RISK_ANALYSIS]

    async def test_empty_intents_reported_as_no_intent(self) -> None:
        """
        LLM 判定无意图时返回空集并标注 llm-no-intent
        """
        llm = _FakeLLM('{"intents": [], "reason": "与测试无关"}')

        result = await _resolver(llm).resolve(AgentRunRequest(text="今天天气不错"), AgentContext())

        assert result.intents == []
        assert result.reason == "llm-no-intent"

    async def test_none_response_falls_back_to_unavailable(self) -> None:
        """
        LLM 未启用（返回 None）时按不可用处理
        """
        llm = _FakeLLM(response=None)

        result = await _resolver(llm).resolve(AgentRunRequest(text="风险"), AgentContext())

        assert result.intents == []
        assert result.reason == "llm-unavailable"

    async def test_llm_exception_falls_back_to_unavailable(self) -> None:
        """
        LLM 调用异常不向编排层抛出，返回空集
        """
        llm = _FakeLLM(error=RuntimeError("boom"))

        result = await _resolver(llm).resolve(AgentRunRequest(text="风险"), AgentContext())

        assert result.intents == []
        assert result.reason == "llm-unavailable"

    async def test_unparseable_output_falls_back(self) -> None:
        """
        输出无法解析为 JSON 时按不可解析处理
        """
        llm = _FakeLLM("抱歉，我无法回答")

        result = await _resolver(llm).resolve(AgentRunRequest(text="风险"), AgentContext())

        assert result.intents == []
        assert result.reason == "llm-unparseable"

    async def test_empty_text_skips_llm_call(self) -> None:
        """
        空文本直接返回，不发起 LLM 调用
        """
        llm = _FakeLLM('{"intents": ["risk_analysis"]}')

        result = await _resolver(llm).resolve(AgentRunRequest(text="  "), AgentContext())

        assert result.intents == []
        assert result.reason == "llm-empty-text"
        assert llm.prompts == []

    async def test_last_intents_included_in_prompt(self) -> None:
        """
        上下文上次意图应拼入提示词供 LLM 参考
        """
        llm = _FakeLLM('{"intents": ["summary"]}')
        context = AgentContext(session_id="s1", last_intents=[AgentType.RISK_ANALYSIS])

        await _resolver(llm).resolve(AgentRunRequest(text="再来一次"), context)

        assert "risk_analysis" in llm.prompts[0]
