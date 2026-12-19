"""
DTO 基类
统一处理 Java 侧 camelCase 与 Python 侧 snake_case 的字段命名差异：
- 输入：同时接受 camelCase 与 snake_case（populate_by_name=True）
- 输出：统一使用 camelCase 别名

@Author ByDWL
"""

from pydantic import BaseModel, ConfigDict
from pydantic.alias_generators import to_camel


class CamelModel(BaseModel):
    """
    camelCase 别名模型基类
    """

    model_config = ConfigDict(
        alias_generator=to_camel,
        populate_by_name=True,
    )
