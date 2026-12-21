"""
提示词 / Prompt 相关常量
集中定义提示词中各段落的字符截断上限与协议约定，
避免 prompts/ 和 agents/master/ 多处各自维护相同的数字。

@Author ByDWL
"""

"""
单条知识 / 记忆上下文在提示词中的最大展示字符数
"""
CONTEXT_ITEM_MAX_CHARS = 500

"""
记忆候选生成时 pattern_key 的最大字符数（来自错误信息截断）
"""
MEMORY_PATTERN_KEY_MAX_CHARS = 120

"""
记忆候选生成时 pattern_value 的最大字符数（来自根因/建议截断）
"""
MEMORY_PATTERN_VALUE_MAX_CHARS = 500

"""
Agent 编排运行 ID 前缀
"""
RUN_ID_PREFIX = "run_"

"""
变更摘要中变更文件的预览条数上限
"""
CHANGE_PREVIEW_FILE_LIMIT = 5

"""
LLM 入 Prompt 前 diff / 执行日志的安全截断上限(字符数)
"""
LLM_INPUT_PREVIEW_MAX_CHARS = 8000
