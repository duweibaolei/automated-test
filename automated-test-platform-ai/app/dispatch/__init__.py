"""
统一动作调度包
所有业务模块以动作描述符注册到注册表，由调度器统一校验入参、编排调用并输出动作目录。

@Author ByDWL
"""

from app.dispatch.contracts import (
    ActionCatalog,
    ActionDescriptor,
    ActionInfo,
    ActionModuleInfo,
    ActionName,
    ActionRequest,
)
from app.dispatch.dispatcher import ActionDispatcher
from app.dispatch.errors import (
    ActionPayloadError,
    ActionResourceNotFoundError,
    DispatchError,
    UnknownActionError,
    format_validation_message,
)
from app.dispatch.registry import ActionRegistry

__all__ = [
    "ActionCatalog",
    "ActionDescriptor",
    "ActionDispatcher",
    "ActionInfo",
    "ActionModuleInfo",
    "ActionName",
    "ActionPayloadError",
    "ActionRegistry",
    "ActionRequest",
    "ActionResourceNotFoundError",
    "DispatchError",
    "UnknownActionError",
    "format_validation_message",
]
