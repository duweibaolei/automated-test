"""
规则用例生成分析器测试

@Author ByDWL
"""

from app.models.enums.result_source import ResultSource
from app.services.case_generation.rule_analyzer import CaseGenerationRuleAnalyzer


class TestCaseGenerationRuleAnalyzer:
    """
    规则用例生成分析器测试
    """

    def test_generates_single_case_without_requirement(self) -> None:
        """
        无需求时生成 1 条用例
        """
        result = CaseGenerationRuleAnalyzer().generate("https://example.com", "登录页", "")

        assert len(result.test_cases) == 1
        assert result.test_cases[0].steps[0].action == "navigate"
        assert result.source == ResultSource.HEURISTIC

    def test_generates_requirement_case(self) -> None:
        """
        有需求时生成 2 条用例
        """
        result = CaseGenerationRuleAnalyzer().generate("https://example.com", "登录页", "验证登录成功")

        assert len(result.test_cases) == 2
        assert result.test_cases[1].assertions == ["满足测试需求：验证登录成功"]
