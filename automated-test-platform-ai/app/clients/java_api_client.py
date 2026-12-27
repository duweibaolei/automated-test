"""
Java 后端只读接口客户端
仅供 Agent 内建工具读取落库数据，不做写操作；统一读取 Java 的 R 响应包络。

@Author ByDWL
"""

import httpx
from pydantic import ValidationError

from app.core.config import get_settings
from app.core.constants.api.response import ResponseCode
from app.models.code_analysis.change_analysis_diff import ChangeAnalysisDiff

"""
单次只读请求的 HTTP 超时（秒）
与 Settings.JAVA_READ_TIMEOUT_SECONDS 不同：后者是 AI 服务校验 Java 侧整体读超时预算用，
本常量仅控制本客户端对 Java 单个只读接口的单次请求等待时间。
"""
JAVA_API_HTTP_TIMEOUT_SECONDS = 8.0


class JavaApiError(RuntimeError):
    """
    Java 只读接口调用失败
    """

    def __init__(self, message: str) -> None:
        """
        初始化异常

        参数：
            message: 错误信息
        """
        super().__init__(message)


async def fetch_change_analysis_diff(analysis_id: int) -> ChangeAnalysisDiff:
    """
    读取变更分析的脱敏补丁

    参数：
        analysis_id: 分析 ID

    返回：
        ChangeAnalysisDiff: 脱敏补丁及截断标记

    异常：
        JavaApiError: 调用失败或响应不合法
    """
    settings = get_settings()
    url = f"{settings.JAVA_SERVICE_URL.rstrip('/')}/api/analysis/changes/{analysis_id}/diff"
    try:
        async with httpx.AsyncClient(timeout=httpx.Timeout(JAVA_API_HTTP_TIMEOUT_SECONDS)) as client:
            response = await client.get(url)
    except httpx.TimeoutException as exc:
        raise JavaApiError(f"读取变更分析差异超时：{exc}") from exc
    except httpx.HTTPError as exc:
        raise JavaApiError(f"读取变更分析差异失败：{exc}") from exc

    if response.status_code >= 400:
        raise JavaApiError(f"读取变更分析差异失败，HTTP {response.status_code}")
    payload = response.json()
    if not isinstance(payload, dict) or payload.get("code") != ResponseCode.SUCCESS:
        raise JavaApiError(
            "变更分析差异响应不合法："
            f"{payload if not isinstance(payload, dict) else payload.get('message')}"
        )
    data = payload.get("data")
    if not isinstance(data, dict):
        raise JavaApiError("变更分析差异响应缺少 data")
    try:
        return ChangeAnalysisDiff.model_validate(data)
    except ValidationError as exc:
        raise JavaApiError(f"变更分析差异响应字段不合法：{exc}") from exc
