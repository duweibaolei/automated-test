"""
规则根因分析器
只负责关键字规则：超时、定位、断言、未知四类判定。

@Author ByDWL
"""

from app.models.root_cause.result import RootCauseResult

"""
各根因分类的置信度
"""
_CONFIDENCE_TIMEOUT = 0.55
_CONFIDENCE_LOCATOR = 0.6
_CONFIDENCE_ASSERTION = 0.5
_CONFIDENCE_UNKNOWN = 0.3

"""
关键字分组
"""
TIMEOUT_KEYWORDS = ("timeout", "timed out", "超时")
LOCATOR_KEYWORDS = ("no such element", "locator", "selector", "元素", "定位")
ASSERTION_KEYWORDS = ("assert", "断言", "expected", "期望")


class RootCauseRuleAnalyzer:
    """
    规则根因分析器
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
        text = f"{error_message} {execution_log}".lower()
        root_cause, suggestions, confidence = self._match_keywords(text)
        return RootCauseResult(
            case_name=case_name,
            root_cause=root_cause,
            confidence=confidence,
            suggestions=suggestions,
            error_message=error_message,
        )

    def _match_keywords(self, text: str) -> tuple[str, list[str], float]:
        """
        按关键字匹配根因分类、建议与置信度

        参数：
            text: 错误信息与执行日志合并后的文本

        返回：
            tuple[str, list[str], float]: 根因描述、建议列表与置信度
        """
        if any(keyword in text for keyword in TIMEOUT_KEYWORDS):
            return (
                "页面或接口响应超时",
                ["检查网络状态与接口响应耗时", "增加显式等待并确认页面加载完成"],
                _CONFIDENCE_TIMEOUT,
            )
        if any(keyword in text for keyword in LOCATOR_KEYWORDS):
            return (
                "元素定位失败",
                ["校验选择器与页面 DOM 是否一致", "确认元素是否位于 iframe 或异步渲染区域"],
                _CONFIDENCE_LOCATOR,
            )
        if any(keyword in text for keyword in ASSERTION_KEYWORDS):
            return (
                "断言结果与期望不一致",
                ["核对期望值与实际值", "确认测试数据是否被其他用例污染"],
                _CONFIDENCE_ASSERTION,
            )
        return (
            "需要结合完整执行日志进一步定位",
            ["补充执行截图与网络请求日志", "在稳定环境重跑以排除偶发因素"],
            _CONFIDENCE_UNKNOWN,
        )
