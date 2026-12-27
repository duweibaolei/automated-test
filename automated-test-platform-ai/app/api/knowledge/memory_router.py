"""
记忆路由
向量化与语义召回只依赖记忆域服务与共享向量内核，不再复用知识域服务。

@Author ByDWL
"""

from typing import cast

from fastapi import APIRouter

from app.composition import get_action_dispatcher
from app.dispatch import ActionName
from app.models.common.response import R
from app.models.memory.request import MemoryEmbedRequest, MemorySearchRequest
from app.models.memory.result import MemoryEmbedResult, MemorySearchResult

router = APIRouter(tags=["记忆"])


@router.post(
    "/api/memory/embed",
    summary="记忆文本向量化",
    description="对记忆文本做批量向量化并返回 base64 向量；记忆落库与去重由 Java 承担",
    response_model=R[MemoryEmbedResult],
)
async def embed_memories(request: MemoryEmbedRequest) -> R[MemoryEmbedResult]:
    """
    向量化记忆文本

    参数：
        request: 向量化请求

    返回：
        R[MemoryEmbedResult]: 向量化结果
    """
    result = await get_action_dispatcher().dispatch_model(ActionName.MEMORY_EMBED, request)
    return R.success(cast(MemoryEmbedResult, result))


@router.post(
    "/api/memory/search",
    summary="记忆语义召回",
    description="向量化查询并对候选记忆做精确余弦打分，返回记忆ID与分数",
    response_model=R[MemorySearchResult],
)
async def search_memories(request: MemorySearchRequest) -> R[MemorySearchResult]:
    """
    语义召回记忆

    参数：
        request: 召回请求

    返回：
        R[MemorySearchResult]: 召回结果
    """
    result = await get_action_dispatcher().dispatch_model(ActionName.MEMORY_SEARCH, request)
    return R.success(cast(MemorySearchResult, result))
