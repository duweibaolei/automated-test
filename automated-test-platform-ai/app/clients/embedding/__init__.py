"""
Embedding 适配器包
对外导出 Embedding HTTP 客户端与连接解析、响应解析、传输重试子模块。

@Author ByDWL
"""

from app.clients.embedding.client import EmbeddingClient

__all__ = ["EmbeddingClient"]
