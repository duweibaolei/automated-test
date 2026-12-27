"""
规则用例生成分析器测试

@Author ByDWL
"""

from app.models.enums.analysis.result_source import ResultSource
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
        有需求时生成覆盖主流程、边界与异常路径的 4 条用例
        """
        result = CaseGenerationRuleAnalyzer().generate("https://example.com", "登录页", "验证登录成功")

        assert [case.name for case in result.test_cases] == [
            "页面加载验证",
            "主流程与业务分支验证",
            "参数边界条件验证",
            "异常处理路径验证",
        ]
        assert result.test_cases[1].assertions == ["满足主流程与业务分支要求：验证登录成功"]
        assert all(case.steps and case.assertions for case in result.test_cases)
        boundary_text = "".join(step.value for step in result.test_cases[2].steps)
        assert all(keyword in boundary_text for keyword in ("空值", "超长", "特殊字符", "非法格式", "临界值"))
        assert "接口失败、校验失败、无权限、重复操作" in result.test_cases[3].steps[1].value
