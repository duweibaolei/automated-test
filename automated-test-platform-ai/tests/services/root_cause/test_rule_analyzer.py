"""
规则根因分析器测试

@Author ByDWL
"""

from app.models.enums.analysis.result_source import ResultSource
from app.services.root_cause.rule_analyzer import RootCauseRuleAnalyzer


class TestRootCauseRuleAnalyzer:
    """
    规则根因分析器测试
    """

    def test_timeout_keyword_maps_to_timeout(self) -> None:
        """
        超时关键字应映射为超时根因
        """
        result = RootCauseRuleAnalyzer().analyze("case", "request timeout", "")

        assert "超时" in result.root_cause
        assert result.confidence == 0.55
        assert result.source == ResultSource.HEURISTIC

    def test_locator_keyword_maps_to_locator(self) -> None:
        """
        定位关键字应映射为定位失败
        """
        result = RootCauseRuleAnalyzer().analyze("case", "no such element: #login", "")

        assert "定位" in result.root_cause
        assert result.confidence == 0.6

    def test_assertion_keyword_maps_to_assertion(self) -> None:
        """
        断言关键字应映射为断言不一致
        """
        result = RootCauseRuleAnalyzer().analyze("case", "expected 1 but found 2", "")

        assert "断言" in result.root_cause
        assert result.confidence == 0.5

    def test_unknown_error_uses_generic_cause(self) -> None:
        """
        未知错误使用通用根因
        """
        result = RootCauseRuleAnalyzer().analyze("case", "something went wrong", "")

        assert "进一步定位" in result.root_cause
        assert result.confidence == 0.3
