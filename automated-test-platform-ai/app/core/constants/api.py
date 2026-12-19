"""
API 响应常量

@Author ByDWL
"""

from enum import IntEnum


class ResponseCode(IntEnum):
    """
    统一响应状态码
    """

    """
    成功
    """
    SUCCESS = 200

    """
    请求参数非法
    """
    BAD_REQUEST = 400

    """
    未认证
    """
    UNAUTHORIZED = 401

    """
    资源不存在
    """
    NOT_FOUND = 404

    """
    请求参数校验失败
    """
    UNPROCESSABLE = 422

    """
    请求体超过上限
    """
    PAYLOAD_TOO_LARGE = 413

    """
    服务内部错误
    """
    INTERNAL_ERROR = 500


# 共享令牌请求头
TOKEN_HEADER = "X-ATP-Token"

# 默认成功响应消息
DEFAULT_SUCCESS_MESSAGE = "操作成功"

# 默认失败响应消息
DEFAULT_ERROR_MESSAGE = "操作失败"

# 请求参数校验失败提示
INVALID_REQUEST_MESSAGE = "请求参数校验失败"

# 未预期异常提示，不向调用方暴露内部实现细节
INTERNAL_ERROR_MESSAGE = "服务内部错误"

# 入站鉴权失败提示
INVALID_SERVICE_TOKEN_MESSAGE = "未提供或共享令牌无效"
