"""
Agent 编排默认值
集中定义总 Agent 与子任务调度器共享的默认参数，避免两处散落硬编码。

@Author ByDWL
"""

"""
单任务默认超时(秒)
"""
DEFAULT_AGENT_TASK_TIMEOUT_SECONDS = 50

"""
单次编排默认总预算(秒)
"""
DEFAULT_AGENT_TOTAL_TIMEOUT_SECONDS = 55

"""
可重试错误的默认重试间隔(秒)
"""
DEFAULT_AGENT_RETRY_INTERVAL_SECONDS = 0.2

"""
单个子任务允许的默认重试次数（首次不算重试，仅指失败后再尝试的次数）
"""
DEFAULT_AGENT_MAX_RETRIES = 1

"""
触发子任务重试所需的最小剩余预算(秒)，低于该值重试必然立即超时
"""
DEFAULT_AGENT_MIN_RETRY_BUDGET_SECONDS = 0.1
