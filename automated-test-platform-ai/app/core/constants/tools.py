"""
工具执行相关常量

@Author ByDWL
"""

"""
单次工具执行默认超时(秒)
供工具描述符与注册装饰器共用，避免两处散落硬编码。
"""
DEFAULT_TOOL_TIMEOUT_SECONDS = 10.0

"""
git diff 工具补丁字符上限的默认值
"""
GIT_DIFF_DEFAULT_MAX_CHARS = 4000

"""
git diff 工具补丁字符上限的允许下限
"""
GIT_DIFF_MIN_MAX_CHARS = 200

"""
git diff 工具补丁字符上限的允许上限
"""
GIT_DIFF_MAX_MAX_CHARS = 20000

"""
git diff 工具单次执行超时(秒)
"""
GIT_DIFF_TOOL_TIMEOUT_SECONDS = 8.0
