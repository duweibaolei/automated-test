"""
测试公共辅助函数
提供路由层替换统一调度器的通用方法，避免各接口测试重复拼装。

@Author ByDWL
"""

import pytest

from app.dispatch import ActionDescriptor, ActionDispatcher, ActionRegistry


def patch_router_dispatcher(
    monkeypatch: pytest.MonkeyPatch,
    router_module: object,
    *descriptors: ActionDescriptor,
) -> ActionDispatcher:
    """
    用指定动作描述符替换路由模块中的统一调度器

    参数：
        monkeypatch: pytest 补丁工具
        router_module: 路由模块对象
        descriptors: 动作描述符列表

    返回：
        ActionDispatcher: 构造出的调度器
    """
    dispatcher = ActionDispatcher(ActionRegistry(descriptors))
    monkeypatch.setattr(router_module, "get_action_dispatcher", lambda: dispatcher)
    return dispatcher
