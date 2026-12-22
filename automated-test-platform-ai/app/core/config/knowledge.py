"""
Embedding 与知识检索配置分区
声明向量化连接、批量、重试、检索候选与切片参数以及请求体上限。

@Author ByDWL
"""

from pydantic import BaseModel

from app.core.constants.knowledge import (
    DEFAULT_KNOWLEDGE_CHUNK_MAX_CHARS,
    DEFAULT_KNOWLEDGE_CHUNK_OVERLAP,
    DEFAULT_KNOWLEDGE_MAX_CHUNKS,
)
from app.core.constants.request_limits import MAX_REQUEST_BYTES as DEFAULT_MAX_REQUEST_BYTES


class KnowledgeSettings(BaseModel):
    """
    Embedding 与知识检索配置
    """

    # ==================== Embedding 配置 ====================

    """
    是否启用向量化；关闭时知识库入库直接报错
    """
    EMBEDDING_ENABLED: bool = False

    """
    Embedding 完整基础地址，为空时回落结构化 LLM 配置的地址，再回落 LLM_BASE_URL
    """
    EMBEDDING_BASE_URL: str = ""

    """
    Embedding 密钥，为空时回落结构化 LLM 配置的密钥，再回落 LLM_API_KEY；内网无鉴权时留空
    """
    EMBEDDING_API_KEY: str = ""

    """
    向量模型名称，必须显式配置
    """
    EMBEDDING_MODEL: str = ""

    """
    向量维度，必须与模型一致且显式配置
    """
    EMBEDDING_DIM: int = 0

    """
    单次 Embedding 请求的文本条数
    """
    EMBEDDING_BATCH_SIZE: int = 16

    """
    Embedding 请求超时(秒)
    """
    EMBEDDING_TIMEOUT: int = 30

    """
    Embedding 失败重试次数（429/5xx/网络异常）
    """
    EMBEDDING_RETRY_TIMES: int = 1

    """
    单次检索允许的候选切片上限
    """
    SEARCH_MAX_CANDIDATES: int = 5000

    """
    单切片最大字符数
    """
    KNOWLEDGE_CHUNK_MAX_CHARS: int = DEFAULT_KNOWLEDGE_CHUNK_MAX_CHARS

    """
    相邻切片重叠字符数
    """
    KNOWLEDGE_CHUNK_OVERLAP: int = DEFAULT_KNOWLEDGE_CHUNK_OVERLAP

    """
    单文档切片数量上限
    """
    KNOWLEDGE_MAX_CHUNKS: int = DEFAULT_KNOWLEDGE_MAX_CHUNKS

    """
    HTTP 请求体最大字节数，超过直接拒绝
    """
    MAX_REQUEST_BYTES: int = DEFAULT_MAX_REQUEST_BYTES
