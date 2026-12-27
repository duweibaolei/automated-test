"""
请求体大小限制中间件
按 Content-Length 拒绝超过配置上限的请求体，避免超大报文进入解析与向量化流程。
未提供 Content-Length 的分块请求放行，由部署层网关限制。

@Author ByDWL
"""

from starlette.datastructures import Headers
from starlette.responses import JSONResponse
from starlette.types import ASGIApp, Receive, Scope, Send

from app.core.config import get_settings
from app.core.constants.api.response import ResponseCode
from app.models.common.response import R


class RequestBodyLimitMiddleware:
    """
    请求体大小限制中间件
    """

    def __init__(self, app: ASGIApp) -> None:
        """
        初始化中间件

        参数：
            app: 下游 ASGI 应用
        """
        self._app = app

    async def __call__(self, scope: Scope, receive: Receive, send: Send) -> None:
        """
        校验请求体大小后转发

        参数：
            scope: ASGI 作用域
            receive: 消息接收器
            send: 消息发送器
        """
        if scope["type"] != "http":
            await self._app(scope, receive, send)
            return

        limit = get_settings().MAX_REQUEST_BYTES
        content_length = Headers(scope=scope).get("content-length")
        if content_length and content_length.isdigit() and int(content_length) > limit:
            body = R[None].error_with_code(
                int(ResponseCode.PAYLOAD_TOO_LARGE),
                f"请求体超过上限 {limit} 字节",
            )
            response = JSONResponse(
                status_code=int(ResponseCode.PAYLOAD_TOO_LARGE),
                content=body.model_dump(mode="json"),
            )
            await response(scope, receive, send)
            return

        await self._app(scope, receive, send)
