"""
健康检查服务测试

@Author ByDWL
"""

from app.core.config import Settings
from app.core.dependency_state import (
    EMBEDDING_DEPENDENCY,
    LLM_DEPENDENCY,
    DependencyState,
)
from app.models.enums.service_status import ServiceStatus
from app.services.health.service import HealthService
from app.services.knowledge.embedding_client import EmbeddingClient


def _settings(**overrides: object) -> Settings:
    """
    构造测试配置

    参数：
        **overrides: 覆盖项

    返回：
        Settings: 应用配置
    """
    base: dict[str, object] = {
        "LLM_ENABLED": False,
        "LLM_MOCK": False,
        "EMBEDDING_ENABLED": False,
    }
    base.update(overrides)
    return Settings(**base)  # type: ignore[arg-type]


def _llm_settings(strict: bool) -> Settings:
    """
    构造启用 LLM 的测试配置

    参数：
        strict: 是否严格模式

    返回：
        Settings: 应用配置
    """
    return _settings(
        LLM_ENABLED=True,
        LLM_BASE_URL="https://llm.test/v1",
        LLM_MODEL="test-model",
        LLM_STRICT_ENABLED=strict,
    )


def _embedding_settings(**overrides: object) -> Settings:
    """
    构造启用向量化的测试配置

    参数：
        **overrides: 覆盖项

    返回：
        Settings: 应用配置
    """
    base: dict[str, object] = {
        "EMBEDDING_ENABLED": True,
        "EMBEDDING_BASE_URL": "https://emb.test/v1",
        "EMBEDDING_MODEL": "emb-model",
        "EMBEDDING_DIM": 3,
    }
    base.update(overrides)
    return _settings(**base)


class TestHealthService:
    """
    健康检查服务测试
    """

    def test_up_when_dependencies_disabled(self) -> None:
        """
        未启用可选依赖时状态为 UP 且无原因
        """
        result = HealthService(_settings()).get_health()

        assert result.status is ServiceStatus.UP
        assert result.reasons == []

    def test_degraded_when_embedding_config_incomplete(self) -> None:
        """
        向量化已启用但配置缺失时为 DEGRADED
        """
        settings = _embedding_settings(EMBEDDING_MODEL="", EMBEDDING_DIM=0)
        result = HealthService(settings, EmbeddingClient(settings)).get_health()

        assert result.status is ServiceStatus.DEGRADED
        assert any("EMBEDDING_MODEL" in reason for reason in result.reasons)

    def test_degraded_after_recent_embedding_failure(self) -> None:
        """
        最近一次向量化失败时即使配置完整也为 DEGRADED
        """
        settings = _embedding_settings()
        state = DependencyState()
        state.record_failure(EMBEDDING_DEPENDENCY, "Embedding 调用超时")
        result = HealthService(settings, EmbeddingClient(settings), state).get_health()

        assert result.status is ServiceStatus.DEGRADED
        assert any("向量化调用失败" in reason for reason in result.reasons)

    def test_degraded_when_llm_failure_has_fallback(self) -> None:
        """
        非严格模式下 LLM 失败回落启发式，状态为 DEGRADED
        """
        state = DependencyState()
        state.record_failure(LLM_DEPENDENCY, "LLM 返回 HTTP 503")
        result = HealthService(_llm_settings(strict=False), state=state).get_health()

        assert result.status is ServiceStatus.DEGRADED
        assert result.llm_mode.value == "llm"

    def test_down_when_strict_llm_failure(self) -> None:
        """
        严格模式下 LLM 失败没有兜底，状态为 DOWN
        """
        state = DependencyState()
        state.record_failure(LLM_DEPENDENCY, "LLM 返回 HTTP 503")
        result = HealthService(_llm_settings(strict=True), state=state).get_health()

        assert result.status is ServiceStatus.DOWN
        assert any("LLM 调用失败" in reason for reason in result.reasons)
