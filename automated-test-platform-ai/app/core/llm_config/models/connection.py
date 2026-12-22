"""
LLM 连接信息模型
定义一次调用实际使用的 provider、模型、地址与密钥。

@Author ByDWL
"""

from pydantic import BaseModel, ConfigDict, Field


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
