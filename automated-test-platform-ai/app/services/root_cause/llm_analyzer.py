"""
LLM 根因分析器
只负责 LLM 路径：组装提示词、调用客户端、提取 JSON、校验模型。

@Author ByDWL
"""

from app.clients.llm import LLMClient
from app.core.constants.prompts import LLM_INPUT_PREVIEW_MAX_CHARS
from app.models.enums.analysis.result_source import ResultSource
from app.models.root_cause.result import RootCauseResult
from app.prompts.analysis.root_cause import ROOT_CAUSE_SYSTEM_PROMPT, ROOT_CAUSE_USER_PROMPT
from app.services.llm.pipeline import analyze_json


class RootCauseLLMAnalyzer:
    """
    LLM 根因分析器
    """

    def __init__(self, client: LLMClient) -> None:
        """
        初始化分析器

        参数：
            client: LLM HTTP 客户端
        """
        self._client = client

    async def analyze(
        self,
        case_name: str,
        error_message: str,
        execution_log: str,
    ) -> RootCauseResult | None:
        """
        使用 LLM 分析根因

        参数：
            case_name: 用例名称
            error_message: 错误信息
            execution_log: 执行日志

        返回：
            RootCauseResult | None: LLM 结果，失败返回 None
        """
        prompt = ROOT_CAUSE_USER_PROMPT.format(
            case_name=case_name,
            error_message=error_message,
            execution_log=execution_log[:LLM_INPUT_PREVIEW_MAX_CHARS] or "(无)",
        )
        return await analyze_json(
            self._client,
            system_prompt=ROOT_CAUSE_SYSTEM_PROMPT,
            user_prompt=prompt,
            result_model=RootCauseResult,
            extra_fields={
                "case_name": case_name,
                "error_message": error_message,
                "source": ResultSource.LLM.value,
            },
            label="根因分析",
        )
