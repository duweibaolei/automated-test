"""
子任务入参契约
按能力拆分的强类型入参，供 planner 构造、子 Agent 窄化使用。

@Author ByDWL
"""

from app.agents.contracts.tasks.case_generation import CaseGenerationTaskInput
from app.agents.contracts.tasks.risk import RiskTaskInput
from app.agents.contracts.tasks.root_cause import RootCauseTaskInput
from app.agents.contracts.tasks.summary import SummaryTaskInput

__all__ = [
    "CaseGenerationTaskInput",
    "RiskTaskInput",
    "RootCauseTaskInput",
    "SummaryTaskInput",
]
