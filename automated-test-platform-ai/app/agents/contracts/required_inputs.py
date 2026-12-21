"""
必填入参常量
唯一维护处：planner 计算 missing_inputs 与子 Agent 声明 required_inputs 共用同一张表，
避免两处漂移。
键名与请求/子任务契约的 camelCase 字段保持一致。

@Author ByDWL
"""

from collections.abc import Mapping
from types import MappingProxyType

from app.agents.contracts.enums.agent_type import AgentType

"""
各 Agent 类型的必填参数（camelCase）
root_cause 的必填项与 RootCauseService.analyze(case_name, error_message, execution_log="")
的真实签名一致：执行日志可选，用例名与错误信息必填。
"""
REQUIRED_INPUTS: Mapping[AgentType, tuple[str, ...]] = MappingProxyType(
    {
        AgentType.RISK_ANALYSIS: ("changedFiles",),
        AgentType.SUMMARY: ("changedFiles",),
        AgentType.ROOT_CAUSE: ("caseName", "errorMessage"),
        AgentType.CASE_GENERATION: ("pageUrl", "pageDescription"),
    }
)
