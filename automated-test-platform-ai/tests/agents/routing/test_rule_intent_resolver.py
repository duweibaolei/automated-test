"""
规则意图识别测试

@Author ByDWL
"""

from app.agents.contracts.context import AgentContext, ContextTurn
from app.agents.contracts.enums.agent_type import AgentType
from app.agents.contracts.input.request import AgentRunRequest
from app.agents.routing.rule_intent_resolver import RuleIntentResolver


async def _resolve(request: AgentRunRequest) -> list[AgentType]:
    """
    执行意图识别

    参数：
        request: 编排请求

    返回：
        list[AgentType]: 识别出的意图
    """
    result = await RuleIntentResolver().resolve(request, AgentContext())
    return result.intents


class TestRuleIntentResolver:
    """
    规则意图识别测试
    """

    async def test_explicit_intents_take_precedence(self) -> None:
        """
        显式 intents 优先于文本关键词
        """
        request = AgentRunRequest(text="看看风险", intents=[AgentType.SUMMARY])

        result = await RuleIntentResolver().resolve(request, AgentContext())

        assert result.intents == [AgentType.SUMMARY]
        assert result.explicit is True
        assert result.reason == "explicit-intents"

    async def test_detects_chinese_keywords(self) -> None:
        """
        中文关键词应识别出多个意图
        """
        intents = await _resolve(AgentRunRequest(text="请分析这次变更的风险和根因"))

        assert intents == [AgentType.RISK_ANALYSIS, AgentType.ROOT_CAUSE]

    async def test_detects_english_keyword(self) -> None:
        """
        英文关键词应命中摘要
        """
        intents = await _resolve(AgentRunRequest(text="Please give me a summary"))

        assert intents == [AgentType.SUMMARY]

    async def test_empty_text_returns_empty(self) -> None:
        """
        空文本不猜意图
        """
        assert await _resolve(AgentRunRequest()) == []

    async def test_unmatched_text_returns_empty(self) -> None:
        """
        无关键词时不猜意图
        """
        result = await RuleIntentResolver().resolve(AgentRunRequest(text="今天天气不错"), AgentContext())

        assert result.intents == []
        assert result.reason == "no-keyword-match"

    async def test_referential_text_reuses_last_intents(self) -> None:
        """
        指代表达沿用上次意图
        """
        context = AgentContext(session_id="s1", last_intents=[AgentType.RISK_ANALYSIS])

        result = await RuleIntentResolver().resolve(AgentRunRequest(text="这次呢"), context)

        assert result.intents == [AgentType.RISK_ANALYSIS]
        assert result.reason == "context-reference"

    async def test_referential_text_falls_back_to_latest_user_turn(self) -> None:
        """
        上次意图缺失时回看最近一条用户消息
        """
        context = AgentContext(
            session_id="s1",
            turns=[
                ContextTurn(role="user", content="帮我生成用例"),
                ContextTurn(role="agent", content="已完成", agent_type="master"),
            ],
        )

        result = await RuleIntentResolver().resolve(AgentRunRequest(text="那就继续"), context)

        assert result.intents == [AgentType.CASE_GENERATION]
        assert result.reason == "context-reference"

    async def test_referential_text_without_history_returns_empty(self) -> None:
        """
        无历史可依时指代表达仍不猜意图
        """
        result = await RuleIntentResolver().resolve(AgentRunRequest(text="这次呢"), AgentContext())

        assert result.intents == []
        assert result.reason == "no-keyword-match"
