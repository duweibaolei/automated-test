"""
子任务结果构造与异常映射
集中构造跳过与失败结果，并把执行异常映射为字符串错误码与可重试判定。

@Author ByDWL
"""

from app.agents.contracts.enums.task_status import TaskStatus
from app.agents.contracts.output.outcome import SubTaskError, SubTaskOutcome
from app.agents.contracts.output.plan import SubTask


def skipped_outcome(task: SubTask) -> SubTaskOutcome:
    """
    构造跳过结果

    参数：
        task: 子任务

    返回：
        SubTaskOutcome: 跳过结果
    """
    missing = ", ".join(task.missing_inputs)
    return SubTaskOutcome(
        task_id=task.task_id,
        agent_type=task.agent_type,
        status=TaskStatus.SKIPPED,
        error=SubTaskError(code="missing_inputs", message=f"缺少必填参数：{missing}", retryable=False),
    )


def failed_outcome(
    task: SubTask,
    code: str,
    message: str,
    retryable: bool,
    retry_count: int,
) -> SubTaskOutcome:
    """
    构造失败结果

    参数：
        task: 子任务
        code: 错误码
        message: 错误信息
        retryable: 是否可重试
        retry_count: 重试次数

    返回：
        SubTaskOutcome: 失败结果
    """
    return SubTaskOutcome(
        task_id=task.task_id,
        agent_type=task.agent_type,
        status=TaskStatus.FAILED,
        error=SubTaskError(code=code, message=message, retryable=retryable),
        retry_count=retry_count,
    )


def is_retryable_error(exc: BaseException) -> bool:
    """
    是否可重试（超时与传输层异常）

    参数：
        exc: 异常

    返回：
        bool: 是否可重试
    """
    return isinstance(exc, OSError)


def error_code(exc: BaseException) -> str:
    """
    映射异常为字符串错误码

    参数：
        exc: 异常

    返回：
        str: 错误码
    """
    if isinstance(exc, TimeoutError):
        return "subtask_timeout"
    if isinstance(exc, OSError):
        return "subtask_transport_error"
    if isinstance(exc, TypeError):
        return "unexpected_inputs"
    return "subtask_failed"
