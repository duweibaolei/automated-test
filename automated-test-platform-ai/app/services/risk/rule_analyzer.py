"""
规则风险评估分析器
只负责确定性规则：基于文件数量、敏感路径、数据库文件判定风险。

@Author ByDWL
"""

from app.core.constants.prompts import CHANGE_PREVIEW_FILE_LIMIT
from app.models.enums.analysis.risk_level import RiskLevel
from app.models.risk.result import RiskAssessmentResult
from app.models.risk.risk_factor import RiskFactor
from app.utils.file_classifier import DATABASE_KEYWORDS, classify_changed_files

"""
高风险触发的最小变更文件数阈值
"""
_HIGH_RISK_FILE_COUNT_THRESHOLD = 10

"""
中风险触发的最小变更文件数阈值
"""
_MEDIUM_RISK_FILE_COUNT_THRESHOLD = 3

"""
高风险路径关键字
"""
HIGH_RISK_KEYWORDS = ("auth", "login", "security", "payment", "order", "user", "permission")


class RiskRuleAnalyzer:
    """
    规则风险评估分析器
    """

    def analyze(
        self,
        changed_files: list[str],
        change_description: str,
    ) -> RiskAssessmentResult:
        """
        使用确定性规则评估风险

        参数：
            changed_files: 变更文件路径列表
            change_description: 变更描述

        返回：
            RiskAssessmentResult: 风险评估结果
        """
        file_count = len(changed_files)
        lowered = [path.lower() for path in changed_files]
        sensitive_files = [
            path
            for path, lower in zip(changed_files, lowered, strict=True)
            if any(keyword in lower for keyword in HIGH_RISK_KEYWORDS)
        ]
        database_files = [
            path
            for path, lower in zip(changed_files, lowered, strict=True)
            if any(keyword in lower for keyword in DATABASE_KEYWORDS)
        ]
        risk_level = self._classify_risk(file_count, sensitive_files, database_files)
        risk_factors = self._build_risk_factors(
            file_count, sensitive_files, database_files, change_description
        )
        affected_areas = classify_changed_files(changed_files)
        if not affected_areas:
            affected_areas = ["待人工确认"]
        return RiskAssessmentResult(
            risk_level=risk_level,
            risk_factors=risk_factors,
            recommendation=(
                f"建议对 {file_count} 个变更文件涉及的模块执行回归测试，"
                f"重点覆盖 {', '.join(affected_areas)}"
            ),
            affected_areas=affected_areas,
        )

    def _classify_risk(
        self,
        file_count: int,
        sensitive_files: list[str],
        database_files: list[str],
    ) -> RiskLevel:
        """
        根据文件数量与敏感路径判定风险等级

        参数：
            file_count: 变更文件数量
            sensitive_files: 敏感文件列表
            database_files: 数据库文件列表

        返回：
            RiskLevel: 风险等级
        """
        if file_count >= _HIGH_RISK_FILE_COUNT_THRESHOLD or sensitive_files:
            return RiskLevel.HIGH
        if file_count >= _MEDIUM_RISK_FILE_COUNT_THRESHOLD or database_files:
            return RiskLevel.MEDIUM
        return RiskLevel.LOW

    def _build_risk_factors(
        self,
        file_count: int,
        sensitive_files: list[str],
        database_files: list[str],
        change_description: str,
    ) -> list[RiskFactor]:
        """
        组装风险因素列表

        参数：
            file_count: 变更文件数量
            sensitive_files: 敏感文件列表
            database_files: 数据库文件列表
            change_description: 变更描述

        返回：
            list[RiskFactor]: 风险因素列表
        """
        risk_factors = [RiskFactor(factor="变更文件数量", value=str(file_count))]
        if sensitive_files:
            risk_factors.append(
                RiskFactor(
                    factor="涉及敏感模块",
                    value=", ".join(sensitive_files[:CHANGE_PREVIEW_FILE_LIMIT]),
                )
            )
        if database_files:
            risk_factors.append(
                RiskFactor(
                    factor="涉及数据库变更",
                    value=", ".join(database_files[:CHANGE_PREVIEW_FILE_LIMIT]),
                )
            )
        risk_factors.append(
            RiskFactor(factor="变更描述", value=change_description or "(无)")
        )
        return risk_factors
