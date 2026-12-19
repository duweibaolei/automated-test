"""
Embedding HTTP 客户端
复用 OpenAI 兼容的 /embeddings 协议；地址、密钥为空时回落 LLM 配置，
模型名与维度必须显式配置，缺失时直接报错而不是猜测。

@Author ByDWL
"""

import asyncio
from collections.abc import Sequence

import httpx
from loguru import logger

from app.clients.http_retry import RETRYABLE_HTTP_STATUS, backoff_seconds
from app.core.config import Settings
from app.core.dependency_state import EMBEDDING_DEPENDENCY, DependencyState
from app.core.llm_config import LlmConfigProvider
from app.services.knowledge.exceptions import KnowledgeEmbeddingError
from app.services.knowledge.vector_math import is_finite_embedding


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

    def _resolve_connection(self) -> tuple[str, str]:
        """
        解析实际地址与密钥
        优先级：EMBEDDING_* 显式配置 > 结构化 LLM 配置的当前 provider > 旧版 LLM_*；
        每个字段独立回落，避免结构化配置下地址与密钥落成空串。

        返回：
            tuple[str, str]: 基础地址与密钥
        """
        base_url = self._settings.EMBEDDING_BASE_URL.strip()
        api_key = self._settings.EMBEDDING_API_KEY.strip()
        if base_url and api_key:
            return base_url, api_key

        connection = self._config_provider.resolve() if self._config_provider is not None else None
        if connection is not None:
            base_url = base_url or connection.base_url
            api_key = api_key or connection.api_key

        return base_url or self._settings.LLM_BASE_URL.strip(), api_key or self._settings.LLM_API_KEY.strip()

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
            KnowledgeEmbeddingError: 未配置、调用失败或响应不合法
        """
        if not texts:
            return []
        try:
            vectors = await self._embed_batches(texts)
        except KnowledgeEmbeddingError as exc:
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
            KnowledgeEmbeddingError: 未配置、调用失败或响应不合法
        """
        self._ensure_ready()

        base_url, api_key = self._resolve_connection()
        batch_size = max(self._settings.EMBEDDING_BATCH_SIZE, 1)
        url = f"{base_url.rstrip('/')}/embeddings"
        headers = self._headers(api_key)
        vectors: list[list[float]] = []

        for offset in range(0, len(texts), batch_size):
            batch = list(texts[offset : offset + batch_size])
            logger.debug(
                "调用 Embedding 接口 | url={} model={} batch={}",
                url,
                self.model,
                len(batch),
            )
            payload = await self._post(url, headers, batch)
            vectors.extend(payload)

        return vectors

    def readiness(self) -> str | None:
        """
        检查向量化配置是否可用

        返回：
            str | None: 缺失原因；未启用或配置完整时返回 None
        """
        if not self._settings.EMBEDDING_ENABLED:
            return None
        base_url, _ = self._resolve_connection()
        if not base_url:
            return "Embedding 已启用但缺少 EMBEDDING_BASE_URL、LLM_BASE_URL 或结构化 LLM 配置"
        if not self.model:
            return "Embedding 已启用但缺少 EMBEDDING_MODEL"
        if self.dim <= 0:
            return "Embedding 已启用但缺少 EMBEDDING_DIM"
        return None

    def _ensure_ready(self) -> None:
        """
        校验配置完整性

        异常：
            KnowledgeEmbeddingError: 未启用或缺少地址、模型、维度
        """
        if not self._settings.EMBEDDING_ENABLED:
            raise KnowledgeEmbeddingError("Embedding 未启用")
        reason = self.readiness()
        if reason is not None:
            raise KnowledgeEmbeddingError(reason)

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

    async def _post(self, url: str, headers: dict[str, str], batch: list[str]) -> list[list[float]]:
        """
        发送单个批次并解析向量，可重试错误按配置重试

        参数：
            url: 接口地址
            headers: 请求头
            batch: 本批文本

        返回：
            list[list[float]]: 本批向量

        异常：
            KnowledgeEmbeddingError: 调用失败或响应不合法
        """
        body = {"model": self.model, "input": batch}
        attempts = max(self._settings.EMBEDDING_RETRY_TIMES, 0) + 1
        client = self._get_client()
        for attempt in range(attempts):
            try:
                response = await client.post(url, headers=headers, json=body)
            except httpx.TimeoutException as exc:
                error = KnowledgeEmbeddingError(f"Embedding 调用超时：{exc}")
            except httpx.HTTPError as exc:
                error = KnowledgeEmbeddingError(f"Embedding 调用失败：{exc}")
            else:
                if response.status_code < 400:
                    return self._parse(response, len(batch))
                error = KnowledgeEmbeddingError(f"Embedding 返回 HTTP {response.status_code}")
                if response.status_code not in RETRYABLE_HTTP_STATUS:
                    raise error
            if attempt + 1 >= attempts:
                raise error
            logger.warning(
                "Embedding 调用失败，准备重试 | attempt={} reason={}",
                attempt + 1,
                error.message,
            )
            await asyncio.sleep(backoff_seconds(attempt))

        raise KnowledgeEmbeddingError("Embedding 调用失败")

    def _parse(self, response: httpx.Response, expected: int) -> list[list[float]]:
        """
        解析 OpenAI 兼容响应

        参数：
            response: HTTP 响应
            expected: 期望向量条数

        返回：
            list[list[float]]: 本批向量

        异常：
            KnowledgeEmbeddingError: 响应结构或维度不合法
        """
        try:
            payload = response.json()
        except ValueError as exc:
            raise KnowledgeEmbeddingError("Embedding 响应不是合法 JSON") from exc

        data = payload.get("data") if isinstance(payload, dict) else None
        if not isinstance(data, list) or len(data) != expected:
            raise KnowledgeEmbeddingError(f"Embedding 响应条数与输入不一致，期望 {expected} 条")

        ordered = sorted(data, key=lambda item: item.get("index", 0) if isinstance(item, dict) else 0)
        vectors: list[list[float]] = []
        for item in ordered:
            embedding = item.get("embedding") if isinstance(item, dict) else None
            if not isinstance(embedding, list) or len(embedding) != self.dim:
                raise KnowledgeEmbeddingError(f"Embedding 维度与配置 {self.dim} 不一致")
            vector = [float(value) for value in embedding]
            if not is_finite_embedding(vector):
                raise KnowledgeEmbeddingError("Embedding 返回向量包含非有限值")
            vectors.append(vector)
        return vectors
