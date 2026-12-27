"""
规则变更摘要分析器测试

@Author ByDWL
"""

from app.models.enums.analysis.result_source import ResultSource
from app.services.summary.rule_analyzer import SummaryRuleAnalyzer


class TestSummaryRuleAnalyzer:
    """
    规则变更摘要分析器测试
    """

    def test_summary_contains_file_count_and_preview(self) -> None:
        """
        摘要应包含文件数量与预览
        """
        files = [f"src/file_{index}.java" for index in range(6)]

        result = SummaryRuleAnalyzer().generate(files)

        assert "6" in result.summary
        assert "src/file_0.java" in result.summary
        assert result.source == ResultSource.HEURISTIC

    def test_suggestions_follow_file_categories(self) -> None:
        """
        测试建议应跟随文件分类
        """
        files = ["src/views/login/index.vue", "src/main/java/com/dwl/UserService.java"]

        result = SummaryRuleAnalyzer().generate(files)

        assert len(result.test_suggestions) == 2
        assert any("前端" in suggestion for suggestion in result.test_suggestions)
        assert any("后端" in suggestion for suggestion in result.test_suggestions)

    def test_unclassified_files_use_smoke_test_suggestion(self) -> None:
        """
        无法分类时给出冒烟测试建议
        """
        result = SummaryRuleAnalyzer().generate(["README"])

        assert result.test_suggestions == ["执行相关模块的冒烟测试"]
