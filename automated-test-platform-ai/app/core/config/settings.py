"""
应用配置聚合
基于 pydantic-settings 聚合各分区配置，支持环境变量和 .env 文件，并校验跨分区超时预算。

@Author ByDWL
"""

from functools import lru_cache
from typing import Self

from pydantic import model_validator
from pydantic_settings import BaseSettings, SettingsConfigDict

from app.core.config.knowledge import KnowledgeSettings
from app.core.config.llm import LlmSettings
from app.core.config.runtime import RuntimeSettings


class Settings(RuntimeSettings, LlmSettings, KnowledgeSettings, BaseSettings):
    """
    应用配置
    从环境变量和 .env 文件读取配置，所有字段均有默认值。
    """

    model_config = SettingsConfigDict(
        env_file=".env",
        env_file_encoding="utf-8",
        case_sensitive=False,
    )

    @model_validator(mode="after")
    def _validate_timeout_budget(self) -> Self:
        """
        校验 LLM 超时与任务、总预算、Java 读超时的关系
        串行调用下必须满足单次 LLM 超时 < 任务预算 < 总预算 < Java 读超时，
        且叠加全部重试后不超过总预算，否则 AI 仍在重试时 Java 已读超时断开。

        返回：
            Self: 配置实例

        异常：
            ValueError: 超时层级或重试预算不成立
        """
        llm_timeout = self.LLM_TIMEOUT
        task_budget = self.AGENT_TASK_TIMEOUT_SECONDS
        total_budget = self.AGENT_TOTAL_TIMEOUT_SECONDS
        read_timeout = self.JAVA_READ_TIMEOUT_SECONDS
        if not llm_timeout < task_budget < total_budget < read_timeout:
            raise ValueError(
                "超时层级必须满足 LLM_TIMEOUT < AGENT_TASK_TIMEOUT_SECONDS "
                "< AGENT_TOTAL_TIMEOUT_SECONDS < JAVA_READ_TIMEOUT_SECONDS"
            )
        attempts = self.LLM_RETRY_TIMES + 1
        if llm_timeout * attempts >= total_budget:
            raise ValueError(
                f"LLM_TIMEOUT({llm_timeout}) × 尝试次数({attempts}) 必须小于 "
                f"AGENT_TOTAL_TIMEOUT_SECONDS({total_budget})，否则重试会超出总预算"
            )
        return self


@lru_cache
def get_settings() -> Settings:
    """
    获取应用配置单例

    返回：
        Settings: 应用配置实例
    """
    return Settings()
