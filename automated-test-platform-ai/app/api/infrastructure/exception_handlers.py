"""
全局异常处理器
把模型调用失败、向量内核异常、动作调度异常、请求校验失败与未预期异常统一转换为 R 结构。

@Author ByDWL
"""

from typing import cast

from fastapi import Request
from fastapi.exceptions import RequestValidationError
from fastapi.responses import JSONResponse
from loguru import logger

from app.clients.exceptions import LLMCallError
from app.core.constants.api.response import INTERNAL_ERROR_MESSAGE, ResponseCode
from app.dispatch import ActionPayloadError, DispatchError, format_validation_message
from app.models.common.response import R
from app.models.enums.llm.llm_status import LLMStatus
from app.models.enums.system.error_code import ErrorCode
from app.vector.errors import VectorError, VectorRequestError


async def handle_llm_call_error(_request: Request, exc: Exception) -> JSONResponse:
    """
    处理 LLM 调用失败
    注册时异常类型已限定为 LLMCallError，此处仅做类型收窄，不再做防御性判断。

    参数：
        _request: 请求对象
        exc: 异常实例（注册时限定为 LLMCallError）

    返回：
        JSONResponse: 统一响应体
    """
    llm_error = cast(LLMCallError, exc)
    code = ErrorCode.LLM_TIMEOUT if llm_error.status == LLMStatus.TIMEOUT else ErrorCode.LLM_CALL_FAILED
    body = R[None].error_with_code(int(code), llm_error.message)
    return JSONResponse(status_code=int(ResponseCode.SUCCESS), content=body.model_dump(mode="json"))


async def handle_vector_error(_request: Request, exc: Exception) -> JSONResponse:
    """
    处理向量内核异常
    请求参数非法返回 HTTP 400；向量化失败沿用 200 + 业务错误码，与 LLM 失败口径一致。

    参数：
        _request: 请求对象
        exc: 异常实例

    返回：
        JSONResponse: 统一响应体

    异常：
        Exception: 非向量内核异常原样抛出
    """
    if not isinstance(exc, VectorError):
        raise exc

    if isinstance(exc, VectorRequestError):
        body = R[None].error_with_code(int(ErrorCode.KNOWLEDGE_SEARCH_ERROR), exc.message)
        return JSONResponse(status_code=int(ResponseCode.BAD_REQUEST), content=body.model_dump(mode="json"))

    body = R[None].error_with_code(int(ErrorCode.KNOWLEDGE_EMBEDDING_ERROR), exc.message)
    return JSONResponse(status_code=int(ResponseCode.SUCCESS), content=body.model_dump(mode="json"))


async def handle_dispatch_error(_request: Request, exc: Exception) -> JSONResponse:
    """
    处理动作调度异常
    入参校验失败返回 HTTP 422 与统一提示；动作或资源不存在返回 HTTP 200 + 业务码 404。

    参数：
        _request: 请求对象
        exc: 异常实例

    返回：
        JSONResponse: 统一响应体

    异常：
        Exception: 非调度异常原样抛出
    """
    if not isinstance(exc, DispatchError):
        raise exc

    if isinstance(exc, ActionPayloadError):
        body = R[None].error_with_code(int(ResponseCode.UNPROCESSABLE), exc.message)
        return JSONResponse(status_code=int(ResponseCode.UNPROCESSABLE), content=body.model_dump(mode="json"))

    body = R[None].error_with_code(int(ResponseCode.NOT_FOUND), exc.message)
    return JSONResponse(status_code=int(ResponseCode.SUCCESS), content=body.model_dump(mode="json"))


async def handle_request_validation_error(
    request: Request,
    exc: Exception,
) -> JSONResponse:
    """
    处理请求参数校验失败
    返回 HTTP 422 与统一 R 结构，并在错误信息中带上首个字段定位，便于调用方排查。

    参数：
        request: 请求对象
        exc: 校验异常

    返回：
        JSONResponse: 统一响应体
    """
    errors = cast(RequestValidationError, exc).errors()
    message = format_validation_message(errors)
    logger.warning(
        "请求参数校验失败",
        path=request.url.path,
        method=request.method,
        errors=errors,
    )
    body = R[None].error_with_code(int(ResponseCode.UNPROCESSABLE), message)
    return JSONResponse(status_code=int(ResponseCode.UNPROCESSABLE), content=body.model_dump(mode="json"))


async def handle_unexpected_error(request: Request, exc: Exception) -> JSONResponse:
    """
    处理未预期异常
    记录完整堆栈，但只向调用方返回统一中文提示，避免泄露内部细节。

    参数：
        request: 请求对象
        exc: 异常实例

    返回：
        JSONResponse: 统一响应体
    """
    logger.exception(
        "接口未预期异常",
        path=request.url.path,
        method=request.method,
        reason=str(exc),
    )
    body = R[None].error_with_code(int(ResponseCode.INTERNAL_ERROR), INTERNAL_ERROR_MESSAGE)
    return JSONResponse(status_code=int(ResponseCode.INTERNAL_ERROR), content=body.model_dump(mode="json"))
