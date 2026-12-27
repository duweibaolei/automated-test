"""
变更分析差异视图
对应 Java 端 ChangeAnalysisDiffVO，仅描述 Agent 只读工具需要的字段。

@Author ByDWL
"""

from app.models.common.base import CamelModel


class ChangeAnalysisDiff(CamelModel):
    """
    变更分析补丁
    """

    """
    脱敏补丁文本，旧分析可能为空
    """
    diff: str | None = None

    """
    补丁是否在落库前被截断
    """
    truncated: bool | None = None
