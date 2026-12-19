"""
根因分析编排服务
只负责编排：优先 LLM，失败或不可用时回落规则。

@Author ByDWL
"""

from app.models.root_cause.result import RootCauseResult
from app.services.llm_fallback import LLMFallbackExecutor
from app.services.root_cause.ports import RootCauseLLMAnalyzerPort, RootCauseRuleAnalyzerPort


class RootCauseService:
    """
    根因分析服务
    """

    def __init__(
        self,
        llm_analyzer: RootCauseLLMAnalyzerPort,
        rule_analyzer: RootCauseRuleAnalyzerPort,
        fallback: LLMFallbackExecutor,
    ) -> None:
        """
        初始化服务

        参数：
            llm_analyzer: LLM 分析器
            rule_analyzer: 规则分析器
            fallback: LLM 回落执行器（由装配点注入）
        """
        self._llm_analyzer = llm_analyzer
        self._rule_analyzer = rule_analyzer
        self._fallback = fallback

    async def analyze(
        self,
        case_name: str,
        error_message: str,
        execution_log: str = "",
    ) -> RootCauseResult:
        """
        分析失败根因

        参数：
            case_name: 用例名称
            error_message: 错误信息
            execution_log: 执行日志

        返回：
            RootCauseResult: 根因分析结果
        """
        return await self._fallback.execute(
            lambda: self._llm_analyzer.analyze(case_name, error_message, execution_log),
            lambda: self._rule_analyzer.analyze(case_name, error_message, execution_log),
            "root-cause",
        )
