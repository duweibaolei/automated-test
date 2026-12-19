"""
Java 只读接口客户端测试

@Author ByDWL
"""

import httpx
import pytest
import respx

from app.clients.java_api_client import JavaApiError, fetch_change_analysis_diff


@respx.mock
async def test_fetch_change_analysis_diff_accepts_nullable_fields() -> None:
    """验证旧分析的空补丁和空截断标记可以正常转换。"""
    respx.get(url__regex=r".*/api/analysis/changes/7/diff$").mock(
        return_value=httpx.Response(
            200,
            json={"code": 200, "message": "success", "data": {"diff": None, "truncated": None}},
        )
    )

    result = await fetch_change_analysis_diff(7)

    assert result.diff is None
    assert result.truncated is None


@respx.mock
async def test_fetch_change_analysis_diff_rejects_invalid_fields() -> None:
    """验证响应字段类型错误时明确抛出客户端异常。"""
    respx.get(url__regex=r".*/api/analysis/changes/8/diff$").mock(
        return_value=httpx.Response(
            200,
            json={"code": 200, "message": "success", "data": {"diff": 123, "truncated": False}},
        )
    )

    with pytest.raises(JavaApiError, match="响应字段不合法"):
        await fetch_change_analysis_diff(8)
