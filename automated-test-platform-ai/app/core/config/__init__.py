"""
AI 服务配置包
按服务运行时、LLM、Embedding 与知识检索分区声明配置，由 Settings 聚合后统一读取。

@Author ByDWL
"""

from app.core.config.settings import Settings, get_settings

__all__ = ["Settings", "get_settings"]
