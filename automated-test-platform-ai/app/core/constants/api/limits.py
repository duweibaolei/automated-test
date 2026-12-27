"""
请求体量上限
集中声明各接口入参的字符数、条数上限与请求体字节上限，避免同一限制在多处散落。

@Author ByDWL
"""

"""
变更文件列表最大条数
"""
MAX_CHANGED_FILES = 200

"""
单个文件路径最大字符数
"""
MAX_PATH_CHARS = 1000

"""
变更描述最大字符数
"""
MAX_CHANGE_DESCRIPTION_CHARS = 20_000

"""
变更差异最大字符数
"""
MAX_DIFF_CHARS = 200_000

"""
知识/记忆上下文最大条数
"""
MAX_CONTEXT_ITEMS = 20

"""
页面 URL 最大字符数
"""
MAX_PAGE_URL_CHARS = 2_000

"""
页面描述最大字符数
"""
MAX_PAGE_DESCRIPTION_CHARS = 20_000

"""
测试需求最大字符数
"""
MAX_REQUIREMENT_CHARS = 10_000

"""
用例名称最大字符数
"""
MAX_CASE_NAME_CHARS = 500

"""
错误信息最大字符数
"""
MAX_ERROR_MESSAGE_CHARS = 20_000

"""
执行日志最大字符数
"""
MAX_EXECUTION_LOG_CHARS = 200_000

"""
知识文档正文最大字符数
"""
MAX_KNOWLEDGE_CONTENT_CHARS = 2_000_000

"""
检索查询文本最大字符数
"""
MAX_QUERY_CHARS = 2_000

"""
单次检索候选最大条数
"""
MAX_KNOWLEDGE_CANDIDATES = 5_000

"""
单次记忆向量化文本最大条数
"""
MAX_MEMORY_TEXTS = 200

"""
单条记忆文本最大字符数
"""
MAX_MEMORY_TEXT_CHARS = 5_000

"""
单次记忆召回候选最大条数
"""
MAX_MEMORY_CANDIDATES = 5_000

"""
HTTP 请求体最大字节数
"""
MAX_REQUEST_BYTES = 8 * 1024 * 1024
