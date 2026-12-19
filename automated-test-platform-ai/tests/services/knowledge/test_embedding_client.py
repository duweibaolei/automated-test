"""
Embedding 客户端测试

@Author ByDWL
"""

import httpx
import pytest
import respx

from app.core.config import Settings
from app.core.dependency_state import EMBEDDING_DEPENDENCY, DependencyState
from app.core.llm_config import LlmConnection
from app.services.knowledge.embedding_client import EmbeddingClient
from app.services.knowledge.exceptions import KnowledgeEmbeddingError

EMBEDDING_URL = "https://emb.test/v1/embeddings"
STRUCTURED_URL = "https://llm.test/v1/embeddings"


class _StructuredProvider:
    """
    固定返回单个连接的结构化配置替身
    """

    def __init__(self, connection: LlmConnection | None) -> None:
        """
        初始化替身

        参数：
            connection: 待返回的连接，None 表示未配置
        """
        self._connection = connection

    def resolve(self, caller_id: str | None = None) -> LlmConnection | None:
        """
        返回预置连接

        参数：
            caller_id: 调用方标识（未使用）

        返回：
            LlmConnection | None: 预置连接
        """
        return self._connection


def _connection() -> LlmConnection:
    """
    构造结构化连接

    返回：
        LlmConnection: 连接信息
    """
    return LlmConnection(
        provider_name="local",
        model_name="chat-model",
        base_url="https://llm.test/v1",
        api_key="structured-key",
        key_id="k1",
    )


def _settings(**overrides: object) -> Settings:
    """
    构造测试配置

    参数：
        **overrides: 覆盖项

    返回：
        Settings: 应用配置
    """
    base: dict[str, object] = {
        "EMBEDDING_ENABLED": True,
        "EMBEDDING_BASE_URL": "https://emb.test/v1",
        "EMBEDDING_API_KEY": "test-key",
        "EMBEDDING_MODEL": "emb-model",
        "EMBEDDING_DIM": 3,
        "EMBEDDING_BATCH_SIZE": 2,
        "EMBEDDING_TIMEOUT": 5,
    }
    base.update(overrides)
    return Settings(**base)  # type: ignore[arg-type]


def _response(vectors: list[list[float]]) -> httpx.Response:
    """
    构造 OpenAI 兼容向量响应

    参数：
        vectors: 向量列表

    返回：
        httpx.Response: 响应对象
    """
    return httpx.Response(
        200,
        json={"data": [{"index": index, "embedding": vector} for index, vector in enumerate(vectors)]},
    )


class TestEmbeddingClient:
    """
    Embedding 客户端测试
    """

    async def test_rejects_when_disabled(self) -> None:
        """
        未启用时应在发请求前失败
        """
        client = EmbeddingClient(_settings(EMBEDDING_ENABLED=False))

        with pytest.raises(KnowledgeEmbeddingError):
            await client.embed(["hello"])

    async def test_rejects_missing_model_or_dim(self) -> None:
        """
        缺少模型或维度应报错
        """
        with pytest.raises(KnowledgeEmbeddingError):
            await EmbeddingClient(_settings(EMBEDDING_MODEL="")).embed(["hello"])
        with pytest.raises(KnowledgeEmbeddingError):
            await EmbeddingClient(_settings(EMBEDDING_DIM=0)).embed(["hello"])

    async def test_rejects_when_no_base_url_available(self) -> None:
        """
        显式地址为空且无结构化配置时应在发请求前失败
        """
        client = EmbeddingClient(
            _settings(EMBEDDING_BASE_URL="", EMBEDDING_API_KEY=""),
            _StructuredProvider(None),
        )

        with pytest.raises(KnowledgeEmbeddingError):
            await client.embed(["hello"])

    @respx.mock
    async def test_falls_back_to_structured_llm_connection(self) -> None:
        """
        显式地址与密钥为空时应复用结构化 LLM 配置
        """
        route = respx.post(STRUCTURED_URL).mock(return_value=_response([[1.0, 0.0, 0.0]]))
        client = EmbeddingClient(
            _settings(EMBEDDING_BASE_URL="", EMBEDDING_API_KEY=""),
            _StructuredProvider(_connection()),
        )

        await client.embed(["hello"])

        assert route.call_count == 1
        assert route.calls[0].request.headers["Authorization"] == "Bearer structured-key"

    @respx.mock
    async def test_explicit_config_overrides_structured_connection(self) -> None:
        """
        显式 EMBEDDING_* 应优先于结构化 LLM 配置
        """
        route = respx.post(EMBEDDING_URL).mock(return_value=_response([[1.0, 0.0, 0.0]]))
        client = EmbeddingClient(_settings(), _StructuredProvider(_connection()))

        await client.embed(["hello"])

        assert route.call_count == 1
        assert route.calls[0].request.headers["Authorization"] == "Bearer test-key"

    @respx.mock
    async def test_sends_bearer_and_returns_vectors(self) -> None:
        """
        应发送密钥并按输入顺序返回向量
        """
        route = respx.post(EMBEDDING_URL).mock(return_value=_response([[1.0, 0.0, 0.0], [0.0, 1.0, 0.0]]))
        client = EmbeddingClient(_settings(EMBEDDING_BATCH_SIZE=2))

        result = await client.embed(["a", "b"])

        assert result == [[1.0, 0.0, 0.0], [0.0, 1.0, 0.0]]
        request = route.calls[0].request
        assert request.headers["Authorization"] == "Bearer test-key"

    @respx.mock
    async def test_splits_into_batches(self) -> None:
        """
        超过批量上限时应分多次请求
        """
        route = respx.post(EMBEDDING_URL).mock(
            side_effect=[
                _response([[1.0, 0.0, 0.0], [0.0, 1.0, 0.0]]),
                _response([[0.0, 0.0, 1.0]]),
            ]
        )

        result = await EmbeddingClient(_settings(EMBEDDING_BATCH_SIZE=2)).embed(["a", "b", "c"])

        assert len(result) == 3
        assert route.call_count == 2

    @respx.mock
    async def test_timeout_raises(self) -> None:
        """
        超时应转换为向量化错误
        """
        respx.post(EMBEDDING_URL).mock(side_effect=httpx.ReadTimeout("timeout"))

        with pytest.raises(KnowledgeEmbeddingError):
            await EmbeddingClient(_settings(EMBEDDING_RETRY_TIMES=0)).embed(["hello"])

    @respx.mock
    async def test_http_error_raises(self) -> None:
        """
        HTTP 错误应转换为向量化错误
        """
        respx.post(EMBEDDING_URL).mock(return_value=httpx.Response(500, json={"error": "boom"}))

        with pytest.raises(KnowledgeEmbeddingError):
            await EmbeddingClient(_settings(EMBEDDING_RETRY_TIMES=0)).embed(["hello"])

    @respx.mock
    async def test_invalid_payload_raises(self) -> None:
        """
        响应条数或维度不合法应报错
        """
        respx.post(EMBEDDING_URL).mock(return_value=httpx.Response(200, json={"data": []}))
        with pytest.raises(KnowledgeEmbeddingError):
            await EmbeddingClient(_settings()).embed(["hello"])

        respx.post(EMBEDDING_URL).mock(return_value=_response([[1.0, 0.0]]))
        with pytest.raises(KnowledgeEmbeddingError):
            await EmbeddingClient(_settings()).embed(["hello"])

    @respx.mock
    async def test_retries_429_then_succeeds(self) -> None:
        """
        429 应重试一次后成功
        """
        route = respx.post(EMBEDDING_URL).mock(
            side_effect=[
                httpx.Response(429, json={"error": "rate limited"}),
                _response([[1.0, 0.0, 0.0]]),
            ]
        )

        result = await EmbeddingClient(_settings(EMBEDDING_RETRY_TIMES=1)).embed(["hello"])

        assert result == [[1.0, 0.0, 0.0]]
        assert route.call_count == 2

    @respx.mock
    async def test_retries_timeout_then_succeeds(self) -> None:
        """
        超时应重试一次后成功
        """
        route = respx.post(EMBEDDING_URL).mock(
            side_effect=[
                httpx.ReadTimeout("timeout"),
                _response([[1.0, 0.0, 0.0]]),
            ]
        )

        result = await EmbeddingClient(_settings(EMBEDDING_RETRY_TIMES=1)).embed(["hello"])

        assert result == [[1.0, 0.0, 0.0]]
        assert route.call_count == 2

    @respx.mock
    async def test_exhausts_retry_and_fails(self) -> None:
        """
        重试次数用尽后应失败，且只重试配置的次数
        """
        route = respx.post(EMBEDDING_URL).mock(return_value=httpx.Response(503, json={"error": "busy"}))

        with pytest.raises(KnowledgeEmbeddingError):
            await EmbeddingClient(_settings(EMBEDDING_RETRY_TIMES=1)).embed(["hello"])

        assert route.call_count == 2

    @respx.mock
    async def test_non_retryable_status_not_retried(self) -> None:
        """
        非 429/5xx 的 4xx 不重试
        """
        route = respx.post(EMBEDDING_URL).mock(return_value=httpx.Response(401, json={"error": "auth"}))

        with pytest.raises(KnowledgeEmbeddingError):
            await EmbeddingClient(_settings(EMBEDDING_RETRY_TIMES=1)).embed(["hello"])

        assert route.call_count == 1

    @respx.mock
    async def test_reuses_single_http_client(
        self,
        monkeypatch: pytest.MonkeyPatch,
    ) -> None:
        """
        多个批次复用同一个 HTTP 客户端
        """
        created: list[httpx.AsyncClient] = []
        original = httpx.AsyncClient

        class _CountingClient(original):
            def __init__(self, *args: object, **kwargs: object) -> None:
                super().__init__(*args, **kwargs)  # type: ignore[arg-type]
                created.append(self)

        monkeypatch.setattr(httpx, "AsyncClient", _CountingClient)
        respx.post(EMBEDDING_URL).mock(
            side_effect=[
                _response([[1.0, 0.0, 0.0], [0.0, 1.0, 0.0]]),
                _response([[0.0, 0.0, 1.0]]),
            ]
        )

        client = EmbeddingClient(_settings(EMBEDDING_BATCH_SIZE=2))
        await client.embed(["a", "b", "c"])
        await client.aclose()

        assert len(created) == 1
        assert created[0].is_closed

    async def test_records_failure_when_config_missing(self) -> None:
        """
        配置缺失导致的失败应记录到依赖状态
        """
        state = DependencyState()
        client = EmbeddingClient(_settings(EMBEDDING_ENABLED=False), state=state)

        with pytest.raises(KnowledgeEmbeddingError):
            await client.embed(["hello"])

        assert state.failure(EMBEDDING_DEPENDENCY) == "Embedding 未启用"

    @respx.mock
    async def test_success_clears_failure_state(self) -> None:
        """
        成功后应清除先前的失败记录
        """
        state = DependencyState()
        state.record_failure(EMBEDDING_DEPENDENCY, "旧失败")
        respx.post(EMBEDDING_URL).mock(return_value=_response([[1.0, 0.0, 0.0]]))

        await EmbeddingClient(_settings(), state=state).embed(["hello"])

        assert state.failure(EMBEDDING_DEPENDENCY) is None

    @respx.mock
    async def test_non_finite_vector_raises(self) -> None:
        """
        响应含 NaN 时应拒绝而不是让 NaN 分数进入检索
        """
        respx.post(EMBEDDING_URL).mock(
            return_value=httpx.Response(
                200,
                content=b'{"data": [{"index": 0, "embedding": [NaN, 0.0, 0.0]}]}',
            )
        )

        with pytest.raises(KnowledgeEmbeddingError, match="非有限"):
            await EmbeddingClient(_settings()).embed(["hello"])
