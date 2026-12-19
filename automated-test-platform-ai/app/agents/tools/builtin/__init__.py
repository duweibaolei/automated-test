"""
内置工具
真实内建工具在此显式列出，供注册表发现；当前提供 git diff 只读工具。

@Author ByDWL
"""

from app.agents.tools.builtin.git_diff import git_diff
from app.agents.tools.decorator import collect_tools
from app.agents.tools.descriptor import ToolDescriptor

"""
内置工具描述符
"""
BUILTIN_TOOLS: tuple[ToolDescriptor, ...] = collect_tools(git_diff)
