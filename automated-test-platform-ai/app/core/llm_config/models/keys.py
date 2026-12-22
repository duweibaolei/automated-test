"""
密钥与模型配置模型
定义密钥条目、模型密钥列表与密钥选择策略；密钥只允许出现在本地未跟踪配置中。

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
            raise ValueError(f"模型 {self.name} 的 caller_keys 指向未知密钥：" + ", ".join(unknown_keys))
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
