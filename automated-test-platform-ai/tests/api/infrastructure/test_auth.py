"""
入站鉴权测试
验证共享令牌校验、401 响应体结构与监听地址安全约束

@Author ByDWL
"""

import pytest
from httpx import AsyncClient

from app.core.config import Settings, get_settings


@pytest.fixture
def configured_token(monkeypatch: pytest.MonkeyPatch) -> str:
    """
    配置共享令牌

    参数：
        monkeypatch: 环境变量补丁工具

    产出：
        str: 已配置的令牌
    """
    token = "atp-ai-test-token-0123456789"
    monkeypatch.setenv("SERVICE_AUTH_TOKEN", token)
    get_settings.cache_clear()
    yield token
    get_settings.cache_clear()


class TestServiceAuth:
    """
    入站鉴权测试
    """

    async def test_missing_token_returns_401_with_r_body(self, client: AsyncClient, configured_token: str) -> None:
        """
        未提供令牌时返回 401 且响应体遵循统一 R 结构
        """
        response = await client.get("/api/health")

        assert response.status_code == 401
        body = response.json()
        assert body["code"] == 401
        assert body["message"]
        assert body["data"] is None

    async def test_wrong_token_returns_401(self, client: AsyncClient, configured_token: str) -> None:
        """
        令牌不匹配时返回 401
        """
        response = await client.get(
            "/api/health",
            headers={"X-ATP-Token": "wrong-token"},
        )

        assert response.status_code == 401
        assert response.json()["code"] == 401

    async def test_correct_token_passes(self, client: AsyncClient, configured_token: str) -> None:
        """
        令牌正确时正常访问业务接口
        """
        response = await client.get(
            "/api/health",
            headers={"X-ATP-Token": configured_token},
        )

        assert response.status_code == 200
        assert response.json()["code"] == 200

    async def test_no_token_configured_allows_loopback_only(self, client: AsyncClient) -> None:
        """
        未配置令牌时允许回环监听下的匿名访问，便于本机联调
        """
        response = await client.get("/api/health")

        assert response.status_code == 200


class TestServiceSecurityConfig:
    """
    监听地址与令牌配置校验
    """

    def test_non_loopback_without_token_rejected(self) -> None:
        """
        非回环监听且未配置令牌时拒绝启动
        """
        with pytest.raises(ValueError, match="SERVICE_AUTH_TOKEN"):
            Settings(SERVICE_HOST="0.0.0.0", SERVICE_AUTH_TOKEN="")

    def test_short_token_rejected(self) -> None:
        """
        令牌过短时拒绝启动
        """
        with pytest.raises(ValueError, match="长度不足"):
            Settings(SERVICE_HOST="0.0.0.0", SERVICE_AUTH_TOKEN="short")

    def test_default_listen_host_is_loopback(self) -> None:
        """
        默认监听回环地址
        """
        settings = Settings()
        assert settings.SERVICE_HOST == "127.0.0.1"
