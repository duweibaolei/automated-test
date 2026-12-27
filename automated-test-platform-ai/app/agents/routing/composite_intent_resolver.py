"""
组合意图识别
规则优先：显式 intents、关键词或指代复用命中时直接采用；全部未命中时由 LLM 兜底。

@Author ByDWL
"""

from app.agents.contracts.context import AgentContext
from app.agents.contracts.input.intent import IntentDetectionResult
from app.agents.contracts.input.request import AgentRunRequest
from app.agents.ports.intent_resolver import IntentResolverPort


class CompositeIntentResolver:
    """
    组合意图识别
    """

    def __init__(self, rule_resolver: IntentResolverPort, llm_resolver: IntentResolverPort) -> None:
        """
        初始化组合意图识别

        参数：
            rule_resolver: 规则识别（优先）
            llm_resolver: LLM 识别（兜底）
        """
        self._rule_resolver = rule_resolver
        self._llm_resolver = llm_resolver

    async def resolve(self, request: AgentRunRequest, context: AgentContext) -> IntentDetectionResult:
        """
        识别意图
        规则命中即返回；未命中时交给 LLM 兜底。

        参数：
            request: 编排请求
            context: 短期上下文

        返回：
            IntentDetectionResult: 意图识别结果
        """
        rule_result = await self._rule_resolver.resolve(request, context)
        if rule_result.intents:
            return rule_result
        return await self._llm_resolver.resolve(request, context)
