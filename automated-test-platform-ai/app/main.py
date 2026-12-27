"""
AutomatedTestPlatform AI 服务应用入口
只负责创建 FastAPI 应用并挂载路由。

@Author ByDWL
"""

from fastapi import FastAPI, Request
from fastapi.exceptions import RequestValidationError
from fastapi.responses import JSONResponse

from app import __version__
from app.api.infrastructure.auth import ServiceAuthError
from app.api.infrastructure.exception_handlers import (
    handle_dispatch_error,
    handle_llm_call_error,
    handle_request_validation_error,
    handle_unexpected_error,
    handle_vector_error,
)
from app.api.infrastructure.request_limits import RequestBodyLimitMiddleware
from app.api.router import api_router
from app.clients.exceptions import LLMCallError
from app.core.constants.api.response import INVALID_SERVICE_TOKEN_MESSAGE, ResponseCode
from app.dispatch import DispatchError
from app.lifecycle import lifespan
from app.models.common.response import R
from app.vector.errors import VectorError

app = FastAPI(
    title="自动化测试平台 AI 服务",
    version=__version__,
    description="""
                 自动化测试平台 AI 服务
                 """,
    lifespan=lifespan,
)

app.add_exception_handler(LLMCallError, handle_llm_call_error)
app.add_exception_handler(VectorError, handle_vector_error)
app.add_exception_handler(DispatchError, handle_dispatch_error)
app.add_exception_handler(RequestValidationError, handle_request_validation_error)
app.add_exception_handler(Exception, handle_unexpected_error)


async def handle_service_auth_error(
    _request: Request,
    exc: Exception,
) -> JSONResponse:
    """
    处理入站鉴权失败
    返回 HTTP 401，响应体遵循统一 R 结构，避免暴露默认 detail 结构。

    参数：
        _request: 请求对象
        exc: 异常实例（注册时限定为 ServiceAuthError）

    返回：
        JSONResponse: 统一响应体
    """
    message = exc.message if isinstance(exc, ServiceAuthError) else INVALID_SERVICE_TOKEN_MESSAGE
    body = R[None].error_with_code(int(ResponseCode.UNAUTHORIZED), message)
    return JSONResponse(status_code=int(ResponseCode.UNAUTHORIZED), content=body.model_dump(mode="json"))


app.add_exception_handler(ServiceAuthError, handle_service_auth_error)
app.add_middleware(RequestBodyLimitMiddleware)
app.include_router(api_router)
