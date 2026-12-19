"""
根因分析能力端口

@Author ByDWL
"""

from typing import Protocol

from app.models.root_cause.result import RootCauseResult


class RootCauseCapabilityPort(Protocol):
    """
    根因分析能力协议
    """

    async def analyze(
        self,
        case_name: str,
        error_message: str,
        execution_log: str = "",
    ) -> RootCauseResult:
        """
        分析根因

        参数：
            case_name: 用例名称
            error_message: 错误信息
            execution_log: 执行日志

        返回：
            RootCauseResult: 根因结果
        """
        ...
