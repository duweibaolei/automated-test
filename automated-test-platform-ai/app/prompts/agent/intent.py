"""
意图识别 Prompt 模板
供规则未命中时的 LLM 兜底识别使用，输出结构与能力名保持稳定契约。

@Author ByDWL
"""

INTENT_SYSTEM_PROMPT = """\
你是自动化测试平台的意图识别器。根据用户输入判断需要执行哪些能力，可选能力如下：

- risk_analysis: 代码变更风险评估
- summary: 变更摘要与测试建议
- root_cause: 测试失败根因分析
- case_generation: 测试用例生成

严格返回以下 JSON 结构：

{
  "intents": ["risk_analysis"],
  "reason": "一句话判断依据"
}

要求：
1. 只返回 JSON，不要输出 Markdown 代码围栏或额外解释
2. intents 只能取上述能力名，可多选；无法判断时返回空数组，不要编造能力名
3. reason 用一句中文说明判断依据
"""

INTENT_USER_PROMPT = """\
用户输入：
{text}

上次识别的意图（可能为空）:
{last_intents}
"""
