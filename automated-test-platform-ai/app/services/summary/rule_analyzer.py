"""
规则变更摘要分析器
只负责确定性规则：根据文件数量、文件列表和分类生成摘要与测试建议。

@Author ByDWL
"""

from app.core.constants.prompts import CHANGE_PREVIEW_FILE_LIMIT
from app.models.summary.result import ChangeSummaryResult
from app.utils.file_classifier import classify_changed_files


class SummaryRuleAnalyzer:
    """
    规则变更摘要分析器
    """

    def generate(self, changed_files: list[str]) -> ChangeSummaryResult:
        """
        使用确定性规则生成摘要

        参数：
            changed_files: 变更文件路径列表

        返回：
            ChangeSummaryResult: 变更摘要结果
        """
        file_count = len(changed_files)
        preview = ", ".join(changed_files[:CHANGE_PREVIEW_FILE_LIMIT])
        if file_count > CHANGE_PREVIEW_FILE_LIMIT:
            preview = f"{preview} 等"

        affected_areas = classify_changed_files(changed_files)
        suggestions = [f"对 {area} 执行回归测试" for area in affected_areas]
        if not suggestions:
            suggestions = ["执行相关模块的冒烟测试"]

        return ChangeSummaryResult(
            summary=f"本次变更共涉及 {file_count} 个文件：{preview}",
            test_suggestions=suggestions,
            changed_files=changed_files,
        )
