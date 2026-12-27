"""
知识与记忆动作模块测试
验证候选向量在动作层解码，且两个业务域互不依赖。

@Author ByDWL
"""

import pytest
from pydantic import Field

from app.dispatch import ActionDescriptor, ActionDispatcher, ActionRegistry
from app.dispatch.modules.knowledge import (
    build_knowledge_prepare_action,
    build_knowledge_search_action,
    build_memory_embed_action,
    build_memory_search_action,
)
from app.models.common.base import CamelModel
from app.vector import VectorCandidate, VectorRequestError, encode_embedding


class _StubResult(CamelModel):
    """测试用结果模型"""

    value: str = Field(default="ok", description="占位值")


class _RecordingPrepareService:
    """记录调用参数的知识入库准备服务"""

    def __init__(self) -> None:
        """初始化"""
        self.contents: list[str] = []

    async def prepare(self, content: str) -> _StubResult:
        """记录正文并返回占位结果"""
        self.contents.append(content)
        return _StubResult()


class _RecordingKnowledgeSearchService:
    """记录调用参数的知识检索服务"""

    def __init__(self) -> None:
        """初始化"""
        self.calls: list[tuple[object, ...]] = []

    async def search(
        self,
        query: str,
        top_k: int,
        threshold: float,
        candidates: list[VectorCandidate],
        embedding_model: str = "",
    ) -> _StubResult:
        """记录参数并返回占位结果"""
        self.calls.append((query, top_k, threshold, candidates, embedding_model))
        return _StubResult()


class _RecordingMemoryService:
    """记录调用参数的记忆服务"""

    def __init__(self) -> None:
        """初始化"""
        self.embed_calls: list[list[str]] = []
        self.search_calls: list[tuple[object, ...]] = []

    async def embed(self, texts: list[str]) -> _StubResult:
        """记录文本并返回占位结果"""
        self.embed_calls.append(list(texts))
        return _StubResult()

    async def search(
        self,
        query: str,
        top_k: int,
        threshold: float,
        candidates: list[VectorCandidate],
        embedding_model: str = "",
    ) -> _StubResult:
        """记录参数并返回占位结果"""
        self.search_calls.append((query, top_k, threshold, candidates, embedding_model))
        return _StubResult()


def _dispatcher(descriptor: ActionDescriptor) -> ActionDispatcher:
    """
    构造仅注册单个动作的调度器

    参数：
        descriptor: 动作描述符

    返回：
        ActionDispatcher: 调度器
    """
    return ActionDispatcher(ActionRegistry([descriptor]))


class TestKnowledgeActions:
    """知识库动作测试"""

    async def test_prepare_maps_content(self) -> None:
        """入库准备动作应透传文档正文"""
        service = _RecordingPrepareService()

        await _dispatcher(build_knowledge_prepare_action(service)).dispatch(
            "knowledge.prepare",
            {"knowledgeBaseId": 1, "documentId": 2, "content": "正文"},
        )

        assert service.contents == ["正文"]

    async def test_search_decodes_candidates(self) -> None:
        """知识检索动作应把 base64 候选解码为候选向量"""
        service = _RecordingKnowledgeSearchService()
        embedding = encode_embedding([1.0, 0.0])

        await _dispatcher(build_knowledge_search_action(service)).dispatch(
            "knowledge.search",
            {
                "query": "登录",
                "topK": 2,
                "threshold": 0.5,
                "embeddingModel": "fake",
                "candidates": [{"chunkId": 7, "dim": 2, "embedding": embedding}],
            },
        )

        query, top_k, threshold, candidates, model = service.calls[0]
        assert (query, top_k, threshold, model) == ("登录", 2, 0.5, "fake")
        assert candidates[0].candidate_id == 7
        assert list(candidates[0].embedding) == [1.0, 0.0]

    async def test_search_invalid_candidate_raises_vector_request_error(self) -> None:
        """非法候选向量应在进入服务前被拒绝"""
        service = _RecordingKnowledgeSearchService()

        with pytest.raises(VectorRequestError, match="向量 base64 非法"):
            await _dispatcher(build_knowledge_search_action(service)).dispatch(
                "knowledge.search",
                {"query": "登录", "candidates": [{"chunkId": 1, "dim": 2, "embedding": "not-base64!!"}]},
            )
        assert service.calls == []


class TestMemoryActions:
    """记忆动作测试"""

    async def test_embed_maps_texts(self) -> None:
        """记忆向量化动作应透传文本列表"""
        service = _RecordingMemoryService()

        await _dispatcher(build_memory_embed_action(service)).dispatch("memory.embed", {"texts": ["a", "b"]})

        assert service.embed_calls == [["a", "b"]]

    async def test_search_decodes_memory_candidates(self) -> None:
        """记忆召回动作应把 base64 候选解码为候选向量"""
        service = _RecordingMemoryService()
        embedding = encode_embedding([0.0, 1.0])

        await _dispatcher(build_memory_search_action(service)).dispatch(
            "memory.search",
            {
                "query": "登录重构",
                "topK": 3,
                "threshold": 0.6,
                "embeddingModel": "fake",
                "candidates": [{"memoryId": 5001, "dim": 2, "embedding": embedding}],
            },
        )

        query, top_k, threshold, candidates, model = service.search_calls[0]
        assert (query, top_k, threshold, model) == ("登录重构", 3, 0.6, "fake")
        assert candidates[0].candidate_id == 5001
        assert list(candidates[0].embedding) == [0.0, 1.0]
