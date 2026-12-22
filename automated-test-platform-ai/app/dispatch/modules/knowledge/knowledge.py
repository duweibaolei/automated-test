"""
知识库动作
把统一动作入参解码为候选向量并映射为知识库服务调用。

@Author ByDWL
"""

from typing import cast

from pydantic import BaseModel

from app.dispatch.contracts import ActionDescriptor, ActionName
from app.models.knowledge.request import KnowledgePrepareRequest, KnowledgeSearchRequest
from app.models.knowledge.result import KnowledgePrepareResult, KnowledgeSearchResult
from app.services.knowledge.prepare_service import KnowledgePrepareService
from app.services.knowledge.search_service import KnowledgeSearchService
from app.vector.encoding import decode_candidate


def build_knowledge_prepare_action(service: KnowledgePrepareService) -> ActionDescriptor:
    """
    构建知识文档入库准备动作描述符

    参数：
        service: 入库准备服务

    返回：
        ActionDescriptor: 动作描述符
    """

    async def handle(request: BaseModel) -> BaseModel:
        payload = cast(KnowledgePrepareRequest, request)
        return await service.prepare(payload.content)

    return ActionDescriptor(
        action=ActionName.KNOWLEDGE_PREPARE,
        summary="切分文档并向量化，返回切片、校验和与向量；写库由 Java 承担",
        request_model=KnowledgePrepareRequest,
        response_model=KnowledgePrepareResult,
        handler=handle,
    )


def build_knowledge_search_action(service: KnowledgeSearchService) -> ActionDescriptor:
    """
    构建知识语义检索动作描述符

    参数：
        service: 知识检索服务

    返回：
        ActionDescriptor: 动作描述符
    """

    async def handle(request: BaseModel) -> BaseModel:
        payload = cast(KnowledgeSearchRequest, request)
        candidates = [decode_candidate(item.chunk_id, item.embedding, item.dim) for item in payload.candidates]
        return await service.search(
            payload.query,
            payload.top_k,
            payload.threshold,
            candidates,
            payload.embedding_model,
        )

    return ActionDescriptor(
        action=ActionName.KNOWLEDGE_SEARCH,
        summary="向量化查询并对候选切片做精确余弦打分，返回切片ID与分数",
        request_model=KnowledgeSearchRequest,
        response_model=KnowledgeSearchResult,
        handler=handle,
    )
