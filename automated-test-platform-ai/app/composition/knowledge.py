"""
组合根向量与知识服务工厂
构造 Embedding 客户端及知识与记忆的入库、检索服务，全部保持单例语义。

@Author ByDWL
"""

from functools import lru_cache

from app.clients.embedding import EmbeddingClient
from app.composition.core import get_dependency_state, get_llm_config_provider
from app.core.config import get_settings
from app.services.knowledge.prepare_service import KnowledgePrepareService
from app.services.knowledge.search_service import KnowledgeSearchService
from app.services.memory.embed_service import MemoryEmbedService
from app.services.memory.search_service import MemorySearchService
from app.vector.search import InMemoryVectorStore


@lru_cache(maxsize=1)
def get_embedding_client() -> EmbeddingClient:
    """
    获取 Embedding 客户端单例

    返回：
        EmbeddingClient: Embedding HTTP 客户端
    """
    return EmbeddingClient(get_settings(), get_llm_config_provider(), get_dependency_state())


@lru_cache(maxsize=1)
def get_knowledge_prepare_service() -> KnowledgePrepareService:
    """
    获取知识文档入库准备服务单例

    返回：
        KnowledgePrepareService: 入库准备服务
    """
    settings = get_settings()
    return KnowledgePrepareService(
        get_embedding_client(),
        max_chars=settings.KNOWLEDGE_CHUNK_MAX_CHARS,
        overlap=settings.KNOWLEDGE_CHUNK_OVERLAP,
        max_chunks=settings.KNOWLEDGE_MAX_CHUNKS,
    )


@lru_cache(maxsize=1)
def get_knowledge_search_service() -> KnowledgeSearchService:
    """
    获取知识检索服务单例

    返回：
        KnowledgeSearchService: 检索服务
    """
    return KnowledgeSearchService(
        get_embedding_client(),
        InMemoryVectorStore(),
        max_candidates=get_settings().SEARCH_MAX_CANDIDATES,
    )


@lru_cache(maxsize=1)
def get_memory_embed_service() -> MemoryEmbedService:
    """
    获取记忆向量化服务单例

    返回：
        MemoryEmbedService: 记忆向量化服务
    """
    return MemoryEmbedService(get_embedding_client())


@lru_cache(maxsize=1)
def get_memory_search_service() -> MemorySearchService:
    """
    获取记忆语义召回服务单例

    返回：
        MemorySearchService: 记忆召回服务
    """
    return MemorySearchService(
        get_embedding_client(),
        InMemoryVectorStore(),
        max_candidates=get_settings().SEARCH_MAX_CANDIDATES,
    )
