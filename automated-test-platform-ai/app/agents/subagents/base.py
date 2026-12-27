"""
能力子 Agent 基类
收敛各能力子 Agent 重复的入参类型校验、计时与结果构造，子类只负责调用对应能力。

@Author ByDWL
"""

import time
from abc import ABC, abstractmethod
from typing import Generic, TypeVar, cast

from pydantic import BaseModel

from app.agents.contracts.context import AgentExecutionContext
from app.agents.contracts.enums.agent_type import AgentType
from app.agents.contracts.enums.task_status import TaskStatus
from app.agents.contracts.output.outcome import CapabilityResult, SubTaskOutcome
from app.agents.contracts.output.plan import SubTask
from app.utils.timing import elapsed_ms

InputT = TypeVar("InputT", bound=BaseModel)


class CapabilitySubAgent(ABC, Generic[InputT]):
    """
    能力子 Agent 基类
    """

    """Agent 类型"""
    name: AgentType

    """必填参数（camelCase）"""
    required_inputs: frozenset[str]

    """允许使用的工具名"""
    allowed_tools: tuple[str, ...] = ()

    """期望的子任务入参类型"""
    input_type: type[BaseModel]

    async def execute(self, task: SubTask, ctx: AgentExecutionContext) -> SubTaskOutcome:
        """
        执行能力子任务

        参数：
            task: 子任务
            ctx: 执行上下文

        返回：
            SubTaskOutcome: 子任务结果

        异常：
            TypeError: 入参类型不匹配
        """
        started = time.perf_counter()
        task_input = self._validate_input(task.inputs)
        result = await self._invoke(task_input)
        return SubTaskOutcome(
            task_id=task.task_id,
            agent_type=self.name,
            status=TaskStatus.SUCCESS,
            result=result,
            latency_ms=elapsed_ms(started),
        )

    def _validate_input(self, task_input: object) -> InputT:
        """
        校验并收窄子任务入参类型

        参数：
            task_input: 子任务入参

        返回：
            InputT: 符合期望类型的入参

        异常：
            TypeError: 入参类型不匹配
        """
        if not isinstance(task_input, self.input_type):
            raise TypeError(f"{self.name.value} 的输入类型不符合预期")
        return cast(InputT, task_input)

    @abstractmethod
    async def _invoke(self, task_input: InputT) -> CapabilityResult:
        """
        调用对应能力

        参数：
            task_input: 已校验的子任务入参

        返回：
            CapabilityResult: 能力结果模型
        """
        ...
