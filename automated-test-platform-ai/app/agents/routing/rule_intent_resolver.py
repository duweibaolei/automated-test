"""
规则意图识别
显式 intents 优先；否则用关键词匹配文本；命中指代表达时复用上次意图（上次意图缺失则
回看最近一条用户消息的关键词）；都不命中返回空集，不猜能力。

@Author ByDWL
"""

from app.agents.contracts.context import AgentContext
from app.agents.contracts.enums.agent_type import AgentType
from app.agents.contracts.input.intent import IntentDetectionResult
from app.agents.contracts.input.request import AgentRunRequest
from app.agents.routing.reference import has_reference

"""
关键词表：Agent 类型 → 关键词（英文统一小写比较）
"""
_KEYWORDS: tuple[tuple[AgentType, tuple[str, ...]], ...] = (
    (AgentType.RISK_ANALYSIS, ("风险", "risk")),
    (AgentType.SUMMARY, ("摘要", "summary", "变更说明")),
    (AgentType.ROOT_CAUSE, ("根因", "root cause", "失败原因", "为什么失败")),
    (AgentType.CASE_GENERATION, ("用例", "test case", "生成用例")),
)


class RuleIntentResolver:
    """
    规则意图识别
    """

    async def resolve(self, request: AgentRunRequest, context: AgentContext) -> IntentDetectionResult:
        """
        识别意图
        显式 intents 优先；其次关键词；文本只含「它/这次/继续」等指代时沿用上次意图。

        参数：
            request: 编排请求
            context: 短期上下文

        返回：
            IntentDetectionResult: 意图识别结果
        """
        explicit = list(dict.fromkeys(request.intents))
        if explicit:
            return IntentDetectionResult(intents=explicit, explicit=True, reason="explicit-intents")

        text = request.text.strip().lower()
        if not text:
            return IntentDetectionResult(intents=[], explicit=False, reason="empty-text")

        matched = _match_keywords(text)
        if matched:
            return IntentDetectionResult(intents=matched, explicit=False, reason="keyword-match")

        if has_reference(text):
            context_intents = _context_intents(context)
            if context_intents:
                return IntentDetectionResult(
                    intents=context_intents, explicit=False, reason="context-reference"
                )

        return IntentDetectionResult(intents=[], explicit=False, reason="no-keyword-match")


def _match_keywords(text: str) -> list[AgentType]:
    """
    按关键词匹配意图

    参数：
        text: 已转小写的文本

    返回：
        list[AgentType]: 命中的意图
    """
    return [agent for agent, keywords in _KEYWORDS if any(keyword in text for keyword in keywords)]


def _context_intents(context: AgentContext) -> list[AgentType]:
    """
    从上下文推断上次意图
    优先取上次识别的意图；缺失时回看最近一条用户消息，用同一关键词表兜底。

    参数：
        context: 短期上下文

    返回：
        list[AgentType]: 上次意图，推断不出时返回空列表
    """
    if context.last_intents:
        return list(dict.fromkeys(context.last_intents))
    for turn in reversed(context.turns):
        if turn.role != "user":
            continue
        matched = _match_keywords(turn.content.lower())
        if matched:
            return matched
    return []
