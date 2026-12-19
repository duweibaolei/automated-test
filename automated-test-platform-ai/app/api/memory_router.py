"""
记忆路由
向量化与语义召回都复用知识库的 Embedding 客户端与候选集打分链路，只是 ID 语义不同。

@Author ByDWL
"""

from fastapi import APIRouter

from app.api.vector_candidates import to_vector_candidate
from app.composition import get_knowledge_search_service, get_memory_embed_service
from app.models.memory.request import MemoryEmbedRequest, MemorySearchRequest
from app.models.memory.result import MemoryEmbedResult, MemoryHit, MemorySearchResult
from app.models.response import R

router = APIRouter(
    tags=[
        "记忆"
    ]
)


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
    result = await get_memory_embed_service().embed(request.texts)
    return R.success(result)


@router.post(
    "/api/memory/search",
    summary="记忆语义召回",
    description="向量化查询并复用知识库的候选集余弦打分，返回记忆ID与分数",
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
    candidates = [
        to_vector_candidate(candidate.memory_id, candidate.embedding, candidate.dim)
        for candidate in request.candidates
    ]
    result = await get_knowledge_search_service().search(
        request.query,
        request.top_k,
        request.threshold,
        candidates,
        request.embedding_model,
    )
    return R.success(
        MemorySearchResult(
            hits=[MemoryHit(memory_id=hit.chunk_id, score=hit.score) for hit in result.hits],
            scored_count=result.scored_count,
            embedding_model=result.embedding_model,
        )
    )
