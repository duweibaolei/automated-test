"""
知识库路由

@Author ByDWL
"""

from fastapi import APIRouter

from app.api.vector_candidates import to_vector_candidate
from app.composition import get_knowledge_prepare_service, get_knowledge_search_service
from app.models.knowledge.request import KnowledgePrepareRequest, KnowledgeSearchRequest
from app.models.knowledge.result import KnowledgePrepareResult, KnowledgeSearchResult
from app.models.response import R

router = APIRouter(
    tags=[
        "知识库"
    ]
)


@router.post(
    "/api/knowledge/prepare",
    summary="知识文档入库准备",
    description="切分文档并向量化，返回切片、校验和与向量；写库由 Java 承担",
    response_model=R[KnowledgePrepareResult],
)
async def prepare_knowledge(request: KnowledgePrepareRequest) -> R[KnowledgePrepareResult]:
    """
    准备知识文档

    参数：
        request: 入库准备请求

    返回：
        R[KnowledgePrepareResult]: 入库准备结果
    """
    result = await get_knowledge_prepare_service().prepare(request.content)
    return R.success(result)


@router.post(
    "/api/knowledge/search",
    summary="知识语义检索",
    description="向量化查询并对候选切片做精确余弦打分，返回切片ID与分数",
    response_model=R[KnowledgeSearchResult],
)
async def search_knowledge(request: KnowledgeSearchRequest) -> R[KnowledgeSearchResult]:
    """
    检索知识库

    参数：
        request: 检索请求

    返回：
        R[KnowledgeSearchResult]: 检索结果
    """
    candidates = [
        to_vector_candidate(candidate.chunk_id, candidate.embedding, candidate.dim)
        for candidate in request.candidates
    ]
    result = await get_knowledge_search_service().search(
        request.query,
        request.top_k,
        request.threshold,
        candidates,
        request.embedding_model,
    )
    return R.success(result)
