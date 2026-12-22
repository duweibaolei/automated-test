"""
动作注册表
维护动作名称到动作描述符的唯一映射，并生成按模块分组的动作目录。

@Author ByDWL
"""

from collections.abc import Iterable

from app.dispatch.contracts import (
    ActionCatalog,
    ActionDescriptor,
    ActionInfo,
    ActionModuleInfo,
    ActionName,
)
from app.dispatch.errors import UnknownActionError


class ActionRegistry:
    """
    动作注册表
    """

    def __init__(self, descriptors: Iterable[ActionDescriptor] | None = None) -> None:
        """
        初始化注册表

        参数：
            descriptors: 初始动作描述符列表
        """
        self._descriptors: dict[ActionName, ActionDescriptor] = {}
        for descriptor in descriptors or ():
            self.register(descriptor)

    def register(self, descriptor: ActionDescriptor) -> None:
        """
        注册动作

        参数：
            descriptor: 动作描述符

        异常：
            ValueError: 同一动作重复注册
        """
        if descriptor.action in self._descriptors:
            raise ValueError(f"动作已注册：{descriptor.action.value}")
        self._descriptors[descriptor.action] = descriptor

    def get(self, action: ActionName | str) -> ActionDescriptor:
        """
        按动作名称获取描述符

        参数：
            action: 动作名称或字符串

        返回：
            ActionDescriptor: 动作描述符

        异常：
            UnknownActionError: 动作名称非法或未注册
        """
        try:
            name = action if isinstance(action, ActionName) else ActionName(action)
        except ValueError as exc:
            raise UnknownActionError(str(action)) from exc
        descriptor = self._descriptors.get(name)
        if descriptor is None:
            raise UnknownActionError(name.value)
        return descriptor

    def actions(self) -> list[ActionDescriptor]:
        """
        获取全部动作描述符，按动作名排序

        返回：
            list[ActionDescriptor]: 动作描述符列表
        """
        return [self._descriptors[key] for key in sorted(self._descriptors, key=lambda item: item.value)]

    def catalog(self) -> ActionCatalog:
        """
        生成按模块分组的动作目录

        返回：
            ActionCatalog: 动作目录
        """
        grouped: dict[str, list[ActionInfo]] = {}
        for descriptor in self.actions():
            grouped.setdefault(descriptor.module, []).append(descriptor.info())
        modules = [ActionModuleInfo(module=name, actions=grouped[name]) for name in sorted(grouped)]
        return ActionCatalog(modules=modules)
