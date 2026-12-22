"""
Embedding HTTP 客户端
只负责批次编排、状态记录与生命周期；连接解析、响应解析与传输重试由子模块承担。
复用 OpenAI 兼容的 /embeddings 协议；地址、密钥为空时回落 LLM 配置，
模型名与维度必须显式配置，缺失时直接报错而不是猜测。

@Author ByDWL
"""

from collections.abc import Sequence

import httpx
from loguru import logger

from app.clients.embedding.connection import readiness_reason, resolve_connection
from app.clients.embedding.response import parse_embedding_response
from app.clients.embedding.transport import post_batch
from app.clients.exceptions import EmbeddingClientError
from app.core.config import Settings
from app.core.dependency_state import EMBEDDING_DEPENDENCY, DependencyState
from app.core.llm_config import LlmConfigProvider


class EmbeddingClient:
    """
    Embedding HTTP 客户端
    进程内复用一个 httpx 客户端，减少批次间的连接建立开销；
    429/5xx 与网络异常按配置重试，其余错误立即失败。
    """

    def __init__(
        self,
        settings: Settings,
        config_provider: LlmConfigProvider | None = None,
        state: DependencyState | None = None,
    ) -> None:
        """
        初始化客户端

        参数：
            settings: 应用配置（由装配点注入）
            config_provider: 结构化 LLM 配置提供者，用于地址与密钥复用
            state: 依赖最近调用状态，用于健康检查
        """
        self._settings = settings
        self._config_provider = config_provider
        self._state = state
        self._client: httpx.AsyncClient | None = None

    def _get_client(self) -> httpx.AsyncClient:
        """
        获取复用的 HTTP 客户端

        返回：
            httpx.AsyncClient: 进程内单例客户端
        """
        if self._client is None or self._client.is_closed:
            self._client = httpx.AsyncClient(
                timeout=httpx.Timeout(self._settings.EMBEDDING_TIMEOUT),
                verify=self._settings.LLM_VERIFY_SSL,
            )
        return self._client

    async def aclose(self) -> None:
        """
        关闭复用的 HTTP 客户端
        """
        if self._client is not None:
            await self._client.aclose()
            self._client = None

    @property
    def model(self) -> str:
        """
        向量模型名称

        返回：
            str: 模型名称
        """
        return self._settings.EMBEDDING_MODEL.strip()

    @property
    def dim(self) -> int:
        """
        向量维度

        返回：
            int: 维度
        """
        return self._settings.EMBEDDING_DIM

    async def embed(self, texts: Sequence[str]) -> list[list[float]]:
        """
        批量向量化

        参数：
            texts: 待向量化文本

        返回：
            list[list[float]]: 与输入同序的向量

        异常：
            EmbeddingClientError: 未配置、调用失败或响应不合法
        """
        if not texts:
            return []
        try:
            vectors = await self._embed_batches(texts)
        except EmbeddingClientError as exc:
            if self._state is not None:
                self._state.record_failure(EMBEDDING_DEPENDENCY, exc.message)
            raise
        if self._state is not None:
            self._state.record_success(EMBEDDING_DEPENDENCY)
        return vectors

    async def _embed_batches(self, texts: Sequence[str]) -> list[list[float]]:
        """
        按批量上限分批请求并汇总向量

        参数：
            texts: 待向量化文本

        返回：
            list[list[float]]: 与输入同序的向量

        异常：
            EmbeddingClientError: 未配置、调用失败或响应不合法
        """
        self._ensure_ready()

        base_url, api_key = resolve_connection(self._settings, self._config_provider)
        batch_size = max(self._settings.EMBEDDING_BATCH_SIZE, 1)
        url = f"{base_url.rstrip('/')}/embeddings"
        headers = self._headers(api_key)
        vectors: list[list[float]] = []

        for offset in range(0, len(texts), batch_size):
            batch = list(texts[offset : offset + batch_size])
            logger.debug("调用 Embedding 接口 | url={} model={} batch={}", url, self.model, len(batch))
            body = {"model": self.model, "input": batch}
            response = await post_batch(self._get_client(), self._settings, url, headers, body)
            vectors.extend(parse_embedding_response(response, len(batch), self.dim))

        return vectors

    def readiness(self) -> str | None:
        """
        检查向量化配置是否可用

        返回：
            str | None: 缺失原因；未启用或配置完整时返回 None
        """
        return readiness_reason(self._settings, self._config_provider)

    def _ensure_ready(self) -> None:
        """
        校验配置完整性

        异常：
            EmbeddingClientError: 未启用或缺少地址、模型、维度
        """
        if not self._settings.EMBEDDING_ENABLED:
            raise EmbeddingClientError("Embedding 未启用")
        reason = self.readiness()
        if reason is not None:
            raise EmbeddingClientError(reason)

    def _headers(self, api_key: str) -> dict[str, str]:
        """
        构造请求头

        参数：
            api_key: 已解析的密钥

        返回：
            dict[str, str]: 请求头
        """
        headers = {"Content-Type": "application/json"}
        if api_key:
            headers["Authorization"] = f"Bearer {api_key}"
        return headers
