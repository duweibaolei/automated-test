"""
意图识别端口

@Author ByDWL
"""

from typing import Protocol

from app.agents.contracts.context import AgentContext
from app.agents.contracts.input.intent import IntentDetectionResult
from app.agents.contracts.input.request import AgentRunRequest


class IntentResolverPort(Protocol):
    """
    意图识别协议
    识别可经 LLM 兜底，因此定义为异步接口。
    """

    async def resolve(self, request: AgentRunRequest, context: AgentContext) -> IntentDetectionResult:
        """
        识别本次请求的意图

        参数：
            request: 编排请求
            context: 短期上下文

        返回：
            IntentDetectionResult: 意图识别结果
        """
        ...
