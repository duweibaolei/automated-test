"""
规则风险评估分析器测试

@Author ByDWL
"""

from app.models.enums.analysis.result_source import ResultSource
from app.models.enums.analysis.risk_level import RiskLevel
from app.services.risk.rule_analyzer import RiskRuleAnalyzer


class TestRiskRuleAnalyzer:
    """
    规则风险评估分析器测试
    """

    def test_many_files_is_high_risk(self) -> None:
        """
        10 个以上文件为高风险
        """
        files = [f"src/file_{index}.java" for index in range(10)]

        result = RiskRuleAnalyzer().analyze(files, "")

        assert result.risk_level == RiskLevel.HIGH
        assert result.source == ResultSource.HEURISTIC

    def test_sensitive_path_is_high_risk(self) -> None:
        """
        敏感路径为高风险
        """
        result = RiskRuleAnalyzer().analyze(["src/main/java/com/dwl/security/AuthFilter.java"], "")

        assert result.risk_level == RiskLevel.HIGH
        assert any("敏感模块" in factor.factor for factor in result.risk_factors)

    def test_three_files_is_medium_risk(self) -> None:
        """
        3-9 个文件为中风险
        """
        files = [f"src/file_{index}.java" for index in range(3)]

        result = RiskRuleAnalyzer().analyze(files, "")

        assert result.risk_level == RiskLevel.MEDIUM

    def test_database_change_is_medium_risk(self) -> None:
        """
        数据库变更至少为中风险
        """
        result = RiskRuleAnalyzer().analyze(["database/V1__init.sql"], "")

        assert result.risk_level == RiskLevel.MEDIUM
        assert any("数据库变更" in factor.factor for factor in result.risk_factors)

    def test_single_normal_file_is_low_risk(self) -> None:
        """
        单个普通文件为低风险
        """
        result = RiskRuleAnalyzer().analyze(["src/utils/Format.java"], "")

        assert result.risk_level == RiskLevel.LOW

    def test_unknown_files_fall_back_to_manual_confirmation(self) -> None:
        """
        无法分类时给出人工确认区域
        """
        result = RiskRuleAnalyzer().analyze(["README"], "")

        assert result.affected_areas == ["待人工确认"]
