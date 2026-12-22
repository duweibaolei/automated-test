"""
记忆动作
把统一动作入参解码为候选向量并映射为记忆服务调用。

@Author ByDWL
"""

from typing import cast

from pydantic import BaseModel

from app.dispatch.contracts import ActionDescriptor, ActionName
from app.models.memory.request import MemoryEmbedRequest, MemorySearchRequest
from app.models.memory.result import MemoryEmbedResult, MemorySearchResult
from app.services.memory.embed_service import MemoryEmbedService
from app.services.memory.search_service import MemorySearchService
from app.vector.encoding import decode_candidate


def build_memory_embed_action(service: MemoryEmbedService) -> ActionDescriptor:
    """
    构建记忆文本向量化动作描述符

    参数：
        service: 记忆向量化服务

    返回：
        ActionDescriptor: 动作描述符
    """

    async def handle(request: BaseModel) -> BaseModel:
        payload = cast(MemoryEmbedRequest, request)
        return await service.embed(payload.texts)

    return ActionDescriptor(
        action=ActionName.MEMORY_EMBED,
        summary="对记忆文本做批量向量化并返回 base64 向量；记忆落库与去重由 Java 承担",
        request_model=MemoryEmbedRequest,
        response_model=MemoryEmbedResult,
        handler=handle,
    )


def build_memory_search_action(service: MemorySearchService) -> ActionDescriptor:
    """
    构建记忆语义召回动作描述符

    参数：
        service: 记忆语义召回服务

    返回：
        ActionDescriptor: 动作描述符
    """

    async def handle(request: BaseModel) -> BaseModel:
        payload = cast(MemorySearchRequest, request)
        candidates = [decode_candidate(item.memory_id, item.embedding, item.dim) for item in payload.candidates]
        return await service.search(
            payload.query,
            payload.top_k,
            payload.threshold,
            candidates,
            payload.embedding_model,
        )

    return ActionDescriptor(
        action=ActionName.MEMORY_SEARCH,
        summary="向量化查询并对候选记忆做精确余弦打分，返回记忆ID与分数",
        request_model=MemorySearchRequest,
        response_model=MemorySearchResult,
        handler=handle,
    )
