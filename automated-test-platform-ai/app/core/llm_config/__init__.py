"""
结构化 LLM 配置
定义 provider → 模型 → 密钥列表的三层配置，并提供本地未跟踪 JSON 文件的加载与密钥选择。
密钥只允许出现在本地未跟踪配置中；本模块不记录、不回显密钥。

@Author ByDWL
"""

from .loader import load_catalog
from .models import (
    ActiveModelRef,
    ApiKeyConfig,
    LlmCatalog,
    LlmConnection,
    ModelConfig,
    ProviderConfig,
    SelectionPolicy,
)
from .provider import LlmConfigProvider

__all__ = [
    "ActiveModelRef",
    "ApiKeyConfig",
    "LlmCatalog",
    "LlmConfigProvider",
    "LlmConnection",
    "ModelConfig",
    "ProviderConfig",
    "SelectionPolicy",
    "load_catalog",
]
