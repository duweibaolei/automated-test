"""
结构化 LLM 配置目录模型
定义 provider、当前启用模型与配置目录校验规则。

@Author ByDWL
"""

from typing import Self

from pydantic import BaseModel, ConfigDict, Field, model_validator

from app.core.llm_config.models.keys import ModelConfig, SelectionPolicy


class ProviderConfig(BaseModel):
    """
    Provider 配置
    """

    model_config = ConfigDict(extra="forbid", frozen=True)

    """
    Provider 名称
    """
    name: str = Field(min_length=1)

    """
    OpenAI 兼容基础地址，必须截到 /v1
    """
    base_url: str = Field(min_length=1)

    """
    模型列表，至少一个
    """
    models: list[ModelConfig] = Field(min_length=1)

    @model_validator(mode="after")
    def _validate_base_url(self) -> Self:
        """
        校验基础地址不带 /chat/completions

        返回：
            Self: 当前 provider 配置

        异常：
            ValueError: 地址包含完整端点
        """
        if self.base_url.rstrip("/").endswith("/chat/completions"):
            raise ValueError(f"provider {self.name} 的 base_url 必须截到 /v1，不能包含 /chat/completions")
        return self

    def model_by_name(self, model_name: str) -> ModelConfig:
        """
        按名称查找模型

        参数：
            model_name: 模型名称

        返回：
            ModelConfig: 模型配置
        """
        return next(item for item in self.models if item.name == model_name)


class ActiveModelRef(BaseModel):
    """
    当前启用的模型
    """

    model_config = ConfigDict(extra="forbid", frozen=True)

    """
    Provider 名称
    """
    provider: str = Field(min_length=1)

    """
    模型名称
    """
    model: str = Field(min_length=1)


class LlmCatalog(BaseModel):
    """
    LLM 配置目录
    """

    model_config = ConfigDict(extra="forbid", frozen=True)

    """
    配置版本
    """
    version: int = 1

    """
    全局密钥选择策略
    """
    selection: SelectionPolicy = "default"

    """
    当前启用的 provider 与模型
    """
    active: ActiveModelRef

    """
    Provider 列表，至少一个
    """
    providers: list[ProviderConfig] = Field(min_length=1)

    @model_validator(mode="after")
    def _validate_catalog(self) -> Self:
        """
        校验版本、名称唯一性与启用模型存在

        返回：
            Self: 当前配置目录

        异常：
            ValueError: 配置不一致
        """
        if self.version != 1:
            raise ValueError(f"不支持的配置版本：{self.version}")

        provider_names = [item.name for item in self.providers]
        if len(provider_names) != len(set(provider_names)):
            raise ValueError("provider 名称重复")

        provider = next((item for item in self.providers if item.name == self.active.provider), None)
        if provider is None:
            raise ValueError(f"active.provider 不存在：{self.active.provider}")

        model_names = [item.name for item in provider.models]
        if len(model_names) != len(set(model_names)):
            raise ValueError(f"provider {provider.name} 的模型名称重复")

        if self.active.model not in model_names:
            raise ValueError(f"active.model 不存在：{self.active.model}")
        return self

    def active_provider(self) -> ProviderConfig:
        """
        获取当前 provider

        返回：
            ProviderConfig: Provider 配置
        """
        return next(item for item in self.providers if item.name == self.active.provider)

    def active_model(self) -> ModelConfig:
        """
        获取当前模型

        返回：
            ModelConfig: 模型配置
        """
        return self.active_provider().model_by_name(self.active.model)
