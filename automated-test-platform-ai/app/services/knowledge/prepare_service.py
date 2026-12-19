"""
文档入库准备服务
只做计算：切分、向量化、校验和与向量编码；写库由 Java 承担。

@Author ByDWL
"""

from app.core.constants.knowledge import DEFAULT_KNOWLEDGE_MAX_CHUNKS
from app.core.digest import sha256_text
from app.models.knowledge.result import KnowledgeChunk, KnowledgePrepareResult
from app.services.knowledge.chunking import DEFAULT_MAX_CHARS, DEFAULT_OVERLAP, split_into_chunks
from app.services.knowledge.exceptions import KnowledgeEmbeddingError, KnowledgeRequestError
from app.services.knowledge.ports import EmbeddingPort
from app.services.knowledge.vector_math import encode_embedding


class KnowledgePrepareService:
    """
    文档入库准备服务
    """

    def __init__(
        self,
        embedding: EmbeddingPort,
        max_chars: int = DEFAULT_MAX_CHARS,
        overlap: int = DEFAULT_OVERLAP,
        max_chunks: int = DEFAULT_KNOWLEDGE_MAX_CHUNKS,
    ) -> None:
        """
        初始化服务

        参数：
            embedding: 向量化协议实现
            max_chars: 单切片最大字符数
            overlap: 相邻切片重叠字符数
            max_chunks: 单文档切片数量上限
        """
        self._embedding = embedding
        self._max_chars = max_chars
        self._overlap = overlap
        self._max_chunks = max_chunks

    async def prepare(self, content: str) -> KnowledgePrepareResult:
        """
        切分并向量化文档

        参数：
            content: 文档正文

        返回：
            KnowledgePrepareResult: 入库准备结果

        异常：
            KnowledgeRequestError: 正文为空、切分参数非法或切片数量超限
            KnowledgeEmbeddingError: 向量化失败或维度不符
        """
        try:
            pieces = split_into_chunks(content, self._max_chars, self._overlap)
        except ValueError as exc:
            raise KnowledgeRequestError(str(exc)) from exc
        if not pieces:
            raise KnowledgeRequestError("文档正文为空")
        if len(pieces) > self._max_chunks:
            raise KnowledgeRequestError(
                f"切片数量 {len(pieces)} 超过上限 {self._max_chunks}，请拆分文档后分批入库"
            )

        vectors = await self._embedding.embed(pieces)
        if len(vectors) != len(pieces):
            raise KnowledgeEmbeddingError(f"向量条数 {len(vectors)} 与切片数 {len(pieces)} 不一致")

        dim = self._embedding.dim
        chunks: list[KnowledgeChunk] = []
        for index, (piece, vector) in enumerate(zip(pieces, vectors, strict=True)):
            if len(vector) != dim:
                raise KnowledgeEmbeddingError(f"向量维度 {len(vector)} 与配置 {dim} 不一致")
            chunks.append(
                KnowledgeChunk(
                    chunk_index=index,
                    content=piece,
                    content_checksum=sha256_text(piece),
                    embedding=encode_embedding(vector),
                )
            )

        return KnowledgePrepareResult(
            document_checksum=sha256_text(content),
            char_count=len(content),
            chunk_count=len(chunks),
            embedding_model=self._embedding.model,
            dim=dim,
            chunks=chunks,
        )
