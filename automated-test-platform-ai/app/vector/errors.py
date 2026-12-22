"""
向量共享内核异常
业务域异常继承本包基类，接口层只需捕获基类即可完成错误映射。

@Author ByDWL
"""


class VectorError(Exception):
    """
    向量内核异常基类
    """

    def __init__(self, message: str) -> None:
        """
        初始化异常

        参数：
            message: 中文错误信息
        """
        super().__init__(message)
        self.message = message


class VectorEmbeddingError(VectorError):
    """
    向量化失败或未配置
    """


class VectorRequestError(VectorError):
    """
    请求参数非法（候选超限、维度不一致、向量编码非法等）
    """
