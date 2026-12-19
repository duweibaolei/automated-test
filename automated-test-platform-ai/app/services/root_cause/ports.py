"""
根因分析服务协议
定义根因分析的两条实现路径，编排层只依赖协议。

@Author ByDWL
"""

from typing import Protocol

from app.models.root_cause.result import RootCauseResult


class RootCauseLLMAnalyzerPort(Protocol):
    """
    LLM 根因分析协议
    """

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
        ...


class RootCauseRuleAnalyzerPort(Protocol):
    """
    规则根因分析协议
    """

    def analyze(
        self,
        case_name: str,
        error_message: str,
        execution_log: str,
    ) -> RootCauseResult:
        """
        使用关键字规则分析根因

        参数：
            case_name: 用例名称
            error_message: 错误信息
            execution_log: 执行日志

        返回：
            RootCauseResult: 根因分析结果
        """
        ...
