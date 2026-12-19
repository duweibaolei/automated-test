"""
超时预算配置测试
验证 LLM 超时 < 任务预算 < 总预算 < Java 读超时，且重试后不超出总预算

@Author ByDWL
"""

import pytest

from app.core.config import Settings


class TestTimeoutBudget:
    """
    超时层级与重试预算
    """

    def test_default_budget_chain_is_valid(self) -> None:
        """
        默认配置满足超时层级与重试预算
        """
        settings = Settings(_env_file=None)

        assert settings.LLM_TIMEOUT < settings.AGENT_TASK_TIMEOUT_SECONDS
        assert settings.AGENT_TASK_TIMEOUT_SECONDS < settings.AGENT_TOTAL_TIMEOUT_SECONDS
        assert settings.AGENT_TOTAL_TIMEOUT_SECONDS < settings.JAVA_READ_TIMEOUT_SECONDS
        assert (
            settings.LLM_TIMEOUT * (settings.LLM_RETRY_TIMES + 1)
            < settings.AGENT_TOTAL_TIMEOUT_SECONDS
        )

    def test_llm_timeout_not_less_than_task_budget_rejected(self) -> None:
        """
        单次 LLM 超时不小于任务预算时拒绝启动
        """
        with pytest.raises(ValueError, match="超时层级"):
            Settings(
                _env_file=None,
                LLM_TIMEOUT=50,
                AGENT_TASK_TIMEOUT_SECONDS=50,
            )

    def test_total_budget_not_less_than_java_read_timeout_rejected(self) -> None:
        """
        总预算不小于 Java 读超时时拒绝启动
        """
        with pytest.raises(ValueError, match="超时层级"):
            Settings(
                _env_file=None,
                AGENT_TOTAL_TIMEOUT_SECONDS=60,
                JAVA_READ_TIMEOUT_SECONDS=60,
            )

    def test_retry_budget_exceeding_total_rejected(self) -> None:
        """
        重试叠加后超出总预算时拒绝启动
        """
        with pytest.raises(ValueError, match="尝试次数"):
            Settings(
                _env_file=None,
                LLM_TIMEOUT=30,
                LLM_RETRY_TIMES=1,
                AGENT_TASK_TIMEOUT_SECONDS=40,
                AGENT_TOTAL_TIMEOUT_SECONDS=50,
                JAVA_READ_TIMEOUT_SECONDS=60,
            )

    def test_retries_disabled_allows_longer_single_timeout(self) -> None:
        """
        关闭重试后允许更大的单次超时
        """
        settings = Settings(
            _env_file=None,
            LLM_TIMEOUT=30,
            LLM_RETRY_TIMES=0,
            AGENT_TASK_TIMEOUT_SECONDS=40,
            AGENT_TOTAL_TIMEOUT_SECONDS=50,
            JAVA_READ_TIMEOUT_SECONDS=60,
        )

        assert settings.LLM_TIMEOUT == 30
