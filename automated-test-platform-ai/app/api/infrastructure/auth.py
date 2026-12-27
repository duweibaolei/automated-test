"""
入站鉴权
只负责校验共享令牌，鉴权失败抛出统一异常，由全局处理器转换为 R 结构。

@Author ByDWL
"""

import secrets

from fastapi import Header

from app.core.config import get_settings
from app.core.constants.api.response import INVALID_SERVICE_TOKEN_MESSAGE, TOKEN_HEADER


class ServiceAuthError(Exception):
    """
    入站鉴权失败
    """

    def __init__(self, message: str) -> None:
        """
        初始化鉴权异常

        参数：
            message: 失败原因
        """
        self.message = message
        super().__init__(message)


async def require_service_token(
    x_atp_token: str | None = Header(default=None, alias=TOKEN_HEADER),
) -> None:
    """
    校验共享令牌

    参数：
        x_atp_token: 请求头中的共享令牌

    异常：
        ServiceAuthError: 未提供或令牌不匹配
    """
    settings = get_settings()
    expected = settings.SERVICE_AUTH_TOKEN.strip()
    # 未配置令牌时只允许回环监听，非回环监听已在配置校验阶段拒绝启动
    if not expected:
        return
    if not x_atp_token or not secrets.compare_digest(x_atp_token, expected):
        raise ServiceAuthError(INVALID_SERVICE_TOKEN_MESSAGE)
