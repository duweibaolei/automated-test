"""
pytest 全局配置
<p>
提供 FastAPI 异步测试客户端，并强制所有测试使用离线启发式模式，避免依赖外部 LLM。
</p>

@Author ByDWL
"""

from collections.abc import AsyncIterator, Iterator

import pytest
from httpx import ASGITransport, AsyncClient

from app.core.config import get_settings
from app.main import app


@pytest.fixture(autouse=True)
def offline_llm(monkeypatch: pytest.MonkeyPatch) -> Iterator[None]:
    """
    强制离线启发式模式

    参数：
        monkeypatch: pytest 环境变量补丁工具

    产出：
        None: 测试执行期间保持离线
    """
    monkeypatch.setenv("LLM_API_KEY", "")
    monkeypatch.setenv("LLM_MOCK", "true")
    get_settings.cache_clear()
    yield
    get_settings.cache_clear()


@pytest.fixture
async def client() -> AsyncIterator[AsyncClient]:
    """
    异步 HTTP 测试客户端

    产出：
        AsyncClient: 异步测试客户端
    """
    transport = ASGITransport(app=app)
    async with AsyncClient(transport=transport, base_url="http://test") as ac:
        yield ac
