"""
依赖最近调用状态
进程内记录外部依赖最近一次成功或失败，供健康检查判断是否降级；
只保存最近一次失败摘要，不缓存业务数据、不跨请求复用调用结果。

@Author ByDWL
"""

"""
向量化依赖标识
"""
EMBEDDING_DEPENDENCY = "embedding"

"""
LLM 依赖标识
"""
LLM_DEPENDENCY = "llm"

"""
失败摘要最大字符数
"""
_MAX_REASON_CHARS = 200


class DependencyState:
    """
    依赖最近调用状态
    """

    def __init__(self) -> None:
        """
        初始化状态记录
        """
        self._failures: dict[str, str] = {}

    def record_success(self, name: str) -> None:
        """
        记录一次成功调用，清除该依赖的失败摘要

        参数：
            name: 依赖标识
        """
        self._failures.pop(name, None)

    def record_failure(self, name: str, reason: str) -> None:
        """
        记录一次失败调用

        参数：
            name: 依赖标识
            reason: 失败摘要
        """
        self._failures[name] = reason[:_MAX_REASON_CHARS]

    def failure(self, name: str) -> str | None:
        """
        读取依赖的最近一次失败摘要

        参数：
            name: 依赖标识

        返回：
            str | None: 失败摘要，最近一次成功或从未调用时为 None
        """
        return self._failures.get(name)
