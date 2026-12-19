"""
结构化 LLM 配置提供者
按全局或模型策略选择密钥，并在进程内维护 round_robin 轮询状态。

@Author ByDWL
"""

import threading
from pathlib import Path

from .loader import load_catalog
from .models import ApiKeyConfig, LlmConnection, ModelConfig, SelectionPolicy


class LlmConfigProvider:
    """
    结构化 LLM 配置提供者
    加载一次配置，按策略为每次调用选择密钥。配置缺失时 resolve 返回 None，
    调用方可回落到旧版 LLM_BASE_URL/LLM_MODEL/LLM_API_KEY。
    """

    def __init__(self, path: str | Path | None) -> None:
        """
        初始化提供者

        参数：
            path: 配置文件路径，None 表示不启用结构化配置
        """
        self._catalog = load_catalog(path)
        self._round_robin_index: dict[str, int] = {}
        self._lock = threading.Lock()

    @property
    def enabled(self) -> bool:
        """
        是否加载到结构化配置

        返回：
            bool: 是否存在配置
        """
        return self._catalog is not None

    def resolve(self, caller_id: str | None = None) -> LlmConnection | None:
        """
        解析本次调用使用的连接

        参数：
            caller_id: 调用方标识；当前 HTTP 契约未传入，调用方可省略

        返回：
            LlmConnection | None: 连接信息，未配置时为 None
        """
        catalog = self._catalog
        if catalog is None:
            return None

        provider = catalog.active_provider()
        model = catalog.active_model()
        policy = model.selection or catalog.selection
        api_key = self._select_key(provider.name, model, policy, caller_id)

        return LlmConnection(
            provider_name=provider.name,
            model_name=model.name,
            base_url=provider.base_url.rstrip("/"),
            api_key=api_key.key,
            key_id=api_key.id,
            owner=api_key.owner,
        )

    def _select_key(
        self,
        provider_name: str,
        model: ModelConfig,
        policy: SelectionPolicy,
        caller_id: str | None,
    ) -> ApiKeyConfig:
        """
        按策略选择密钥
        caller：按调用方映射选，未命中回落默认密钥；round_robin：进程内轮询；
        default：默认密钥优先，否则第一把。未识别策略不会出现，类型与校验已限定。

        参数：
            provider_name: Provider 名称
            model: 模型配置
            policy: 选择策略
            caller_id: 调用方标识

        返回：
            ApiKeyConfig: 选中的密钥
        """
        if policy == "caller" and caller_id:
            key_id = model.caller_keys.get(caller_id)
            if key_id is not None:
                return model.key_by_id(key_id)

        if policy == "round_robin":
            counter_key = f"{provider_name}/{model.name}"
            with self._lock:
                index = self._round_robin_index.get(counter_key, 0)
                self._round_robin_index[counter_key] = index + 1
            return model.keys[index % len(model.keys)]

        if model.default_key is not None:
            return model.key_by_id(model.default_key)
        return model.keys[0]
