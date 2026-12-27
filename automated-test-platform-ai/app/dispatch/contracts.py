"""
统一动作调度契约
定义动作名称、动作描述符、动作目录等模型，供注册表、调度器与动作接口共享。

@Author ByDWL
"""

from collections.abc import Awaitable, Callable
from dataclasses import dataclass
from enum import Enum
from typing import Any

from pydantic import BaseModel, Field

from app.models.common.base import CamelModel


class ActionName(str, Enum):
    """
    统一动作名称
    命名规则为「模块.动作」，模块前缀与业务域对应，供目录分组与调度路由使用。
    """

    """风险评估"""
    RISK_ASSESS = "risk.assess"

    """变更摘要"""
    SUMMARY_GENERATE = "summary.generate"

    """根因分析"""
    ROOT_CAUSE_ANALYZE = "root_cause.analyze"

    """用例生成"""
    CASE_GENERATION_GENERATE = "case_generation.generate"

    """知识文档入库准备"""
    KNOWLEDGE_PREPARE = "knowledge.prepare"

    """知识语义检索"""
    KNOWLEDGE_SEARCH = "knowledge.search"

    """记忆文本向量化"""
    MEMORY_EMBED = "memory.embed"

    """记忆语义召回"""
    MEMORY_SEARCH = "memory.search"

    """同步编排"""
    AGENT_RUN = "agent.run"

    """异步编排"""
    AGENT_SUBMIT = "agent.submit"

    """查询编排结果"""
    AGENT_GET_RUN = "agent.get_run"

    """健康检查"""
    HEALTH_CHECK = "health.check"


"""动作处理器签名：接收已校验的请求模型，返回业务结果模型"""
ActionHandler = Callable[[BaseModel], Awaitable[BaseModel]]


@dataclass(frozen=True)
class ActionDescriptor:
    """
    动作描述符
    描述一个业务动作的名称、说明、请求与响应模型以及处理器。
    """

    """动作名称"""
    action: ActionName

    """动作摘要说明"""
    summary: str

    """请求模型类型"""
    request_model: type[BaseModel]

    """响应模型类型，未声明时为 None"""
    response_model: type[BaseModel] | None

    """动作处理器"""
    handler: ActionHandler

    @property
    def module(self) -> str:
        """
        动作所属模块名

        返回：
            str: 动作名中 "." 之前的模块前缀
        """
        return self.action.value.split(".", 1)[0]

    def info(self) -> "ActionInfo":
        """
        转换为动作目录项

        返回：
            ActionInfo: 动作目录项
        """
        return ActionInfo(
            action=self.action.value,
            module=self.module,
            summary=self.summary,
            request_model=self.request_model.__name__,
            response_model=self.response_model.__name__ if self.response_model is not None else None,
        )


class ActionRequest(CamelModel):
    """
    统一动作请求
    所有业务动作可经统一入口以动作名与入参载荷调用。
    """

    """动作名称"""
    action: str = Field(
        ...,
        min_length=1,
        description="动作名称（模块.动作）",
        examples=["risk.assess"],
    )

    """动作入参载荷"""
    payload: dict[str, Any] = Field(
        default_factory=dict,
        description="动作入参载荷",
        examples=[{"changedFiles": ["src/service/UserService.java"]}],
    )


class ActionInfo(CamelModel):
    """
    动作目录项
    """

    """动作名称"""
    action: str = Field(..., description="动作名称", examples=["risk.assess"])

    """所属模块"""
    module: str = Field(..., description="所属模块", examples=["risk"])

    """动作摘要说明"""
    summary: str = Field(..., description="动作摘要说明", examples=["基于代码变更分析结果进行风险评估"])

    """请求模型类名"""
    request_model: str = Field(..., description="请求模型类名", examples=["RiskAssessmentRequest"])

    """响应模型类名，未声明时为空"""
    response_model: str | None = Field(
        default=None,
        description="响应模型类名",
        examples=["RiskAssessmentResult"],
    )


class ActionModuleInfo(CamelModel):
    """
    动作模块分组
    """

    """模块名称"""
    module: str = Field(..., description="模块名称", examples=["knowledge"])

    """模块下的动作列表"""
    actions: list[ActionInfo] = Field(
        ...,
        description="模块下的动作列表",
        examples=[[{"action": "risk.assess", "module": "risk"}]],
    )


class ActionCatalog(CamelModel):
    """
    动作目录
    """

    """按模块分组的动作列表"""
    modules: list[ActionModuleInfo] = Field(
        ...,
        description="按模块分组的动作列表",
        examples=[[{"module": "risk", "actions": [{"action": "risk.assess"}]}]],
    )
