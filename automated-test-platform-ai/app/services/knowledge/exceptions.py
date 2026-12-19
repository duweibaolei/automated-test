"""
知识库服务异常

@Author ByDWL
"""


class KnowledgeError(Exception):
    """
    知识库异常基类
    """

    def __init__(self, message: str) -> None:
        """
        初始化异常

        参数：
            message: 中英双语错误信息
        """
        super().__init__(message)
        self.message = message


class KnowledgeEmbeddingError(KnowledgeError):
    """
    向量化失败或未配置
    """


class KnowledgeRequestError(KnowledgeError):
    """
    请求参数非法（候选超限、维度不一致等）
    """
