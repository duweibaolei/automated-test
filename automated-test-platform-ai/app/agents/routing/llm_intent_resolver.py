"""
LLM 意图识别
规则未命中时的兜底：调用 LLM 判断意图，输出解析失败、LLM 未启用或调用异常时
一律返回空集并标注原因，由调用方按「未识别到意图」既有路径处理。

@Author ByDWL
"""

from loguru import logger

from app.agents.contracts.context import AgentContext
from app.agents.contracts.enums.agent_type import AgentType
from app.agents.contracts.input.intent import IntentDetectionResult
from app.agents.contracts.input.request import AgentRunRequest
from app.clients.llm import LLMClient
from app.prompts.agent.intent import INTENT_SYSTEM_PROMPT, INTENT_USER_PROMPT
from app.utils.json_extract import extract_json_object

"""
Agent 类型合法取值集合，用于过滤 LLM 输出
"""
_VALID_TYPES: frozenset[str] = frozenset(agent.value for agent in AgentType)


class LlmIntentResolver:
    """
    LLM 意图识别
    """

    def __init__(self, llm_client: LLMClient) -> None:
        """
        初始化 LLM 意图识别

        参数：
            llm_client: LLM 客户端
        """
        self._llm_client = llm_client

    async def resolve(self, request: AgentRunRequest, context: AgentContext) -> IntentDetectionResult:
        """
        调用 LLM 识别意图
        空文本直接返回空集，不发起调用。

        参数：
            request: 编排请求
            context: 短期上下文

        返回：
            IntentDetectionResult: 识别结果；任何失败均返回空集
        """
        text = request.text.strip()
        if not text:
            return IntentDetectionResult(intents=[], explicit=False, reason="llm-empty-text")

        prompt = INTENT_USER_PROMPT.format(
            text=text,
            last_intents=", ".join(agent.value for agent in context.last_intents) or "（无）",
        )
        try:
            raw = await self._llm_client.generate(prompt, INTENT_SYSTEM_PROMPT)
        except Exception as exc:
            logger.warning("LLM 意图识别调用失败，按未识别处理 | {}", exc)
            return IntentDetectionResult(intents=[], explicit=False, reason="llm-unavailable")

        if not raw:
            return IntentDetectionResult(intents=[], explicit=False, reason="llm-unavailable")

        intents = _parse_intents(raw)
        if intents is None:
            logger.warning("LLM 意图识别输出无法解析，按未识别处理")
            return IntentDetectionResult(intents=[], explicit=False, reason="llm-unparseable")
        reason = "llm-match" if intents else "llm-no-intent"
        return IntentDetectionResult(intents=intents, explicit=False, reason=reason)


def _parse_intents(raw: str) -> list[AgentType] | None:
    """
    解析 LLM 输出为意图列表

    参数：
        raw: LLM 返回文本

    返回：
        list[AgentType] | None: 去重后的合法意图；整体结构无法解析时返回 None
    """
    payload = extract_json_object(raw)
    if payload is None or not isinstance(payload.get("intents"), list):
        return None
    intents: list[AgentType] = []
    for item in payload["intents"]:
        if isinstance(item, str) and item in _VALID_TYPES:
            intents.append(AgentType(item))
    return list(dict.fromkeys(intents))
