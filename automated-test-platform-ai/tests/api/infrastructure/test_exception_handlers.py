"""
全局异常处理测试
验证参数校验失败与未预期异常都返回统一 R 结构，且不泄露内部细节

@Author ByDWL
"""

from unittest.mock import patch

import pytest
from fastapi import Request
from httpx import AsyncClient

from app.api.analysis import case_generation_router
from app.api.infrastructure.exception_handlers import handle_unexpected_error
from app.core.constants.api.response import INTERNAL_ERROR_MESSAGE, INVALID_REQUEST_MESSAGE, ResponseCode


class TestValidationError:
    """
    请求参数校验失败
    """

    async def test_validation_error_returns_422_with_r_body(self, client: AsyncClient) -> None:
        """
        请求体缺少必填字段时返回 422 与统一响应体
        """
        response = await client.post("/api/case-generation", json={"pageUrl": ""})

        assert response.status_code == 422
        body = response.json()
        assert body["code"] == int(ResponseCode.UNPROCESSABLE)
        assert INVALID_REQUEST_MESSAGE in body["message"]
        assert body["data"] is None

    @pytest.mark.parametrize(
        ("payload", "expected_field"),
        [
            ({"pageDescription": "登录页"}, "pageUrl"),
            ({"pageUrl": "https://example.com", "pageDescription": ""}, "pageDescription"),
        ],
    )
    async def test_message_contains_field_path(
        self,
        client: AsyncClient,
        payload: dict[str, str],
        expected_field: str,
    ) -> None:
        """
        校验失败信息包含出错字段名
        """
        response = await client.post("/api/case-generation", json=payload)

        assert response.status_code == 422
        assert expected_field in response.json()["message"]


class TestUnexpectedError:
    """
    未预期异常兜底
    """

    async def test_handler_returns_500_without_detail(self) -> None:
        """
        未预期异常返回 500 且只给出通用提示
        """
        request = Request(
            {
                "type": "http",
                "method": "POST",
                "path": "/api/case-generation",
                "headers": [],
                "query_string": b"",
            }
        )

        response = await handle_unexpected_error(request, RuntimeError("内部堆栈细节"))

        assert response.status_code == 500
        body = response.body.decode("utf-8")
        assert INTERNAL_ERROR_MESSAGE in body
        assert "内部堆栈细节" not in body
        assert str(int(ResponseCode.INTERNAL_ERROR)) in body

    async def test_route_error_not_swallowed_by_llm_handler(self, client: AsyncClient) -> None:
        """
        非 LLM 异常不会被 LLM 处理器吞掉
        """
        with (
            patch.object(
                case_generation_router,
                "get_action_dispatcher",
                side_effect=RuntimeError("内部堆栈细节"),
            ),
            pytest.raises(RuntimeError),
        ):
            await client.post(
                "/api/case-generation",
                json={
                    "pageUrl": "https://example.com",
                    "pageDescription": "登录页",
                },
            )
