"""
Agent 编排请求模型
Java 侧一次编排的入参：会话、文本、显式意图与四个能力的平铺参数，避免 Agent 侧感知
各能力原有的独立请求模型。

@Author ByDWL
"""

from pydantic import Field

from app.agents.contracts.enums.agent_type import AgentType
from app.models.common.base import CamelModel


class AgentRunRequest(CamelModel):
    """
    Agent 编排请求
    """

    """编排运行 ID（调用方生成，缺省由 AI 生成）
    """
    run_id: str = Field(
        default="",
        description="编排运行ID（调用方生成，缺省由AI生成）",
        examples=["run_3f2504e04f8911d39a0c0305e82c3301"],
    )

    """会话 ID
    """
    session_id: str = Field(default="", description="会话ID")

    """用户输入文本
    """
    text: str = Field(default="", description="用户输入文本")

    """显式意图列表（优先于文本识别）
    """
    intents: list[AgentType] = Field(default_factory=list, description="显式意图列表")

    """变更文件路径列表
    """
    changed_files: list[str] = Field(default_factory=list, description="变更文件路径列表")

    """变更描述
    """
    change_description: str = Field(default="", description="变更描述")

    """变更差异内容
    """
    diff_content: str = Field(default="", description="变更差异内容")

    """用例名称
    """
    case_name: str = Field(default="", description="用例名称")

    """错误信息
    """
    error_message: str = Field(default="", description="错误信息")

    """执行日志
    """
    execution_log: str = Field(default="", description="执行日志")

    """页面 URL
    """
    page_url: str = Field(default="", description="页面URL")

    """页面描述
    """
    page_description: str = Field(default="", description="页面描述")

    """测试需求描述
    """
    requirement: str = Field(default="", description="测试需求描述")


class AgentRunQuery(CamelModel):
    """
    Agent 编排结果查询请求
    """

    """编排运行 ID
    """
    run_id: str = Field(
        ...,
        min_length=1,
        description="编排运行ID",
        examples=["run_3f2504e04f8911d39a0c0305e82c3301"],
    )
