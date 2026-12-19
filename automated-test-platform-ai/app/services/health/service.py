"""
健康检查服务
组装健康状态：区分 UP/DEGRADED/DOWN，并反映 Embedding 配置完整性与依赖最近调用结果。

@Author ByDWL
"""

from app import __version__
from app.core.config import Settings, get_settings
from app.core.dependency_state import (
    EMBEDDING_DEPENDENCY,
    LLM_DEPENDENCY,
    DependencyState,
)
from app.models.enums.llm_mode import LLMMode
from app.models.enums.service_status import ServiceStatus
from app.models.health import HealthResult
from app.services.knowledge.embedding_client import EmbeddingClient

"""
状态严重程度，用于在多条降级原因中取最严重级别
"""
_SEVERITY = {
    ServiceStatus.UP: 0,
    ServiceStatus.DEGRADED: 1,
    ServiceStatus.DOWN: 2,
}


class HealthService:
    """
    健康检查服务
    """

    def __init__(
        self,
        settings: Settings | None = None,
        embedding: EmbeddingClient | None = None,
        state: DependencyState | None = None,
    ) -> None:
        """
        初始化服务

        参数：
            settings: 应用配置，缺省读取全局配置
            embedding: 向量化客户端，用于检查配置完整性
            state: 依赖最近调用状态
        """
        self._settings = settings
        self._embedding = embedding
        self._state = state

    def get_health(self) -> HealthResult:
        """
        获取健康状态

        返回：
            HealthResult: 健康检查结果
        """
        settings = self._settings or get_settings()
        status = ServiceStatus.UP
        reasons: list[str] = []

        embedding_reason = self._embedding.readiness() if self._embedding is not None else None
        if embedding_reason:
            status = _worse(status, ServiceStatus.DEGRADED)
            reasons.append(embedding_reason)

        if self._state is not None:
            embedding_failure = self._state.failure(EMBEDDING_DEPENDENCY)
            if embedding_failure:
                status = _worse(status, ServiceStatus.DEGRADED)
                reasons.append(f"最近一次向量化调用失败：{embedding_failure}")
            llm_failure = self._state.failure(LLM_DEPENDENCY)
            if llm_failure:
                strict = settings.LLM_STRICT_ENABLED and settings.llm_enabled
                status = ServiceStatus.DOWN if strict else _worse(status, ServiceStatus.DEGRADED)
                reasons.append(f"最近一次 LLM 调用失败：{llm_failure}")

        return HealthResult(
            status=status,
            version=__version__,
            llm_mode=LLMMode.LLM if settings.llm_enabled else LLMMode.MOCK,
            reasons=reasons,
        )


def _worse(current: ServiceStatus, candidate: ServiceStatus) -> ServiceStatus:
    """
    取两个状态中更严重的一个

    参数：
        current: 当前状态
        candidate: 候选状态

    返回：
        ServiceStatus: 更严重的状态
    """
    return candidate if _SEVERITY[candidate] > _SEVERITY[current] else current
