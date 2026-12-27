"""
组合意图识别测试
<p>
验证规则优先、LLM 兜底与双未命中路径。
</p>

@Author ByDWL
"""

from app.agents.contracts.context import AgentContext
from app.agents.contracts.enums.agent_type import AgentType
from app.agents.contracts.input.request import AgentRunRequest
from app.agents.routing.composite_intent_resolver import CompositeIntentResolver
from app.agents.routing.llm_intent_resolver import LlmIntentResolver
from app.agents.routing.rule_intent_resolver import RuleIntentResolver


class _FakeLLM:
    """
    假 LLM 客户端
    """

    def __init__(self, response: str | None = None) -> None:
        self._response = response
        self.calls = 0

    async def generate(self, prompt: str, system_prompt: str | None = None) -> str | None:
        self.calls += 1
        return self._response


def _composite(llm: _FakeLLM) -> CompositeIntentResolver:
    """
    构造组合识别器（真实规则识别 + 真实 LLM 识别 + 假客户端）

    参数：
        llm: 假 LLM 客户端

    返回：
        CompositeIntentResolver: 组合识别器
    """
    return CompositeIntentResolver(
        RuleIntentResolver(),
        LlmIntentResolver(llm),  # type: ignore[arg-type]
    )


class TestCompositeIntentResolver:
    """
    组合意图识别测试
    """

    async def test_rule_hit_skips_llm(self) -> None:
        """
        规则命中时直接返回，不调用 LLM
        """
        llm = _FakeLLM('{"intents": ["summary"]}')

        result = await _composite(llm).resolve(
            AgentRunRequest(text="帮我看看风险"), AgentContext()
        )

        assert result.intents == [AgentType.RISK_ANALYSIS]
        assert result.reason == "keyword-match"
        assert llm.calls == 0

    async def test_rule_miss_falls_back_to_llm(self) -> None:
        """
        规则未命中时由 LLM 兜底识别
        """
        llm = _FakeLLM('{"intents": ["summary"], "reason": "询问总结"}')

        result = await _composite(llm).resolve(
            AgentRunRequest(text="帮我把这次改动整理成说明"), AgentContext()
        )

        assert result.intents == [AgentType.SUMMARY]
        assert result.reason == "llm-match"
        assert llm.calls == 1

    async def test_both_miss_returns_empty(self) -> None:
        """
        规则与 LLM 均未命中时返回空集
        """
        llm = _FakeLLM('{"intents": []}')

        result = await _composite(llm).resolve(
            AgentRunRequest(text="今天天气不错"), AgentContext()
        )

        assert result.intents == []
        assert result.reason == "llm-no-intent"

    async def test_explicit_intents_returned_directly(self) -> None:
        """
        显式 intents 由规则直接命中，不经 LLM
        """
        llm = _FakeLLM('{"intents": ["risk_analysis"]}')

        result = await _composite(llm).resolve(
            AgentRunRequest(text="随便什么", intents=[AgentType.ROOT_CAUSE]), AgentContext()
        )

        assert result.intents == [AgentType.ROOT_CAUSE]
        assert result.explicit is True
        assert llm.calls == 0
