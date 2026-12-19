"""
任务计划 Prompt 模板
供多意图编排时的 LLM 计划分支使用：LLM 只决定执行顺序与依赖，
入参补槽、缺参检测等仍由规则计划承担。

@Author ByDWL
"""

PLAN_SYSTEM_PROMPT = """\
你是自动化测试平台的任务编排规划器。给定一组待执行能力，请安排它们的执行顺序与依赖关系。

可用能力说明：
- risk_analysis: 代码变更风险评估
- summary: 变更摘要与测试建议
- root_cause: 测试失败根因分析
- case_generation: 测试用例生成

严格返回以下 JSON 结构：

{
  "tasks": [
    {"agent_type": "summary", "depends_on": []},
    {"agent_type": "risk_analysis", "depends_on": ["summary"]}
  ]
}

要求：
1. 只返回 JSON，不要输出 Markdown 代码围栏或额外解释
2. tasks 必须恰好包含要求的能力各一次，不得增删或改名
3. depends_on 只能引用 tasks 中出现的能力名，且不得形成循环依赖
4. 能力之间没有明确依据时，depends_on 一律留空（留空的能力会并行执行）
5. agent_type 列表中的顺序即执行顺序，先执行的能力放在前面
"""

PLAN_USER_PROMPT = """\
用户输入：
{text}

本次需要安排的能力（各安排一次）:
{intents}
"""
