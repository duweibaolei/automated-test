"""
知识库路由

@Author ByDWL
"""

from typing import cast

from fastapi import APIRouter

from app.composition import get_action_dispatcher
from app.dispatch import ActionName
from app.models.common.response import R
from app.models.knowledge.request import KnowledgePrepareRequest, KnowledgeSearchRequest
from app.models.knowledge.result import KnowledgePrepareResult, KnowledgeSearchResult

router = APIRouter(tags=["知识库"])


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
    result = await get_action_dispatcher().dispatch_model(ActionName.KNOWLEDGE_PREPARE, request)
    return R.success(cast(KnowledgePrepareResult, result))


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
    result = await get_action_dispatcher().dispatch_model(ActionName.KNOWLEDGE_SEARCH, request)
    return R.success(cast(KnowledgeSearchResult, result))
