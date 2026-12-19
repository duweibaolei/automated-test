"""
带来源标记的业务结果基类
统一声明"结果来源"与"LLM 调用状态"两个字段，避免各能力重复定义、
也避免回落执行器与规则分析器各自写入导致组合矛盾。

@Author ByDWL
"""

from pydantic import Field

from app.models.base import CamelModel
from app.models.enums.llm_status import LLMStatus
from app.models.enums.result_source import ResultSource


class SourcedResult(CamelModel):
    """
    带来源标记的业务结果
    """

    """结果来源

    默认值取"启发式"：未声明来源时绝不冒充真实 LLM 结果；
    真实 LLM 路径由 LLM 分析器显式声明，回落路径由执行器统一改写。
    """
    source: ResultSource = Field(default=ResultSource.HEURISTIC, description="结果来源")

    """
    LLM 调用状态
    """
    llm_status: LLMStatus = Field(default=LLMStatus.OK, description="LLM 调用状态")
