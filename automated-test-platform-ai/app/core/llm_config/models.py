"""
结构化 LLM 配置数据模型
定义 provider → 模型 → 密钥列表的三层配置，以及一次调用使用的连接信息。
密钥只允许出现在本地未跟踪配置中；本模块不记录、不回显密钥。

@Author ByDWL
"""

from typing import Literal, Self

from pydantic import BaseModel, ConfigDict, Field, model_validator

SelectionPolicy = Literal["default", "round_robin", "caller"]


class ApiKeyConfig(BaseModel):
    """
    密钥条目
    key 字段使用 repr=False，避免对象被打印时泄露密钥。
    """

    model_config = ConfigDict(extra="forbid", frozen=True)

    """
    密钥标识，同一模型内唯一
    """
    id: str = Field(min_length=1)

    """
    密钥明文，只存在于本地未跟踪配置
    """
    key: str = Field(min_length=1, repr=False)

    """
    归属人
    """
    owner: str = ""

    """
    备注
    """
    remark: str = ""


class ModelConfig(BaseModel):
    """
    模型与密钥列表
    """

    model_config = ConfigDict(extra="forbid", frozen=True)

    """
    模型名称
    """
    name: str = Field(min_length=1)

    """
    密钥列表，至少一把
    """
    keys: list[ApiKeyConfig] = Field(min_length=1)

    """
    默认密钥标识；为空时使用列表第一把
    """
    default_key: str | None = None

    """
    密钥选择策略，覆盖全局配置
    """
    selection: SelectionPolicy | None = None

    """
    调用方标识到密钥标识的映射，供 caller 策略使用
    """
    caller_keys: dict[str, str] = Field(default_factory=dict)

    @model_validator(mode="after")
    def _validate_keys(self) -> Self:
        """
        校验密钥标识唯一性、默认密钥与调用方映射

        返回：
            Self: 当前模型配置

        异常：
            ValueError: 配置不一致
        """
        key_ids = [item.id for item in self.keys]
        if len(key_ids) != len(set(key_ids)):
            raise ValueError(f"模型 {self.name} 的密钥 id 重复")
        if self.default_key is not None and self.default_key not in key_ids:
            raise ValueError(f"模型 {self.name} 的 default_key 不存在")
        unknown_keys = sorted(set(self.caller_keys.values()) - set(key_ids))
        if unknown_keys:
            raise ValueError(
                f"模型 {self.name} 的 caller_keys 指向未知密钥：" + ", ".join(unknown_keys)
            )
        return self

    def key_by_id(self, key_id: str) -> ApiKeyConfig:
        """
        按标识查找密钥

        参数：
            key_id: 密钥标识

        返回：
            ApiKeyConfig: 密钥条目
        """
        return next(item for item in self.keys if item.id == key_id)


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


class LlmConnection(BaseModel):
    """
    一次调用使用的连接信息
    """

    model_config = ConfigDict(frozen=True)

    """
    Provider 名称
    """
    provider_name: str

    """
    模型名称
    """
    model_name: str

    """
    基础地址
    """
    base_url: str

    """
    密钥明文
    """
    api_key: str = Field(repr=False)

    """
    密钥标识
    """
    key_id: str

    """
    密钥归属
    """
    owner: str = ""
