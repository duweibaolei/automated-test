"""
LLM 任务计划测试
<p>
用假 LLM 客户端验证顺序重排、depends_on 填充与各类校验失败降级。
</p>

@Author ByDWL
"""

from app.agents.contracts.context import AgentContext
from app.agents.contracts.enums.agent_type import AgentType
from app.agents.contracts.input.request import AgentRunRequest
from app.agents.master.planning.llm_planner import LlmTaskPlanner


class _FakeLLM:
    """
    假 LLM 客户端
    """

    def __init__(self, response: str | None = None, error: Exception | None = None) -> None:
        self._response = response
        self._error = error
        self.prompts: list[str] = []

    async def generate(self, prompt: str, system_prompt: str | None = None) -> str | None:
        self.prompts.append(prompt)
        if self._error is not None:
            raise self._error
        return self._response


def _planner(llm: _FakeLLM) -> LlmTaskPlanner:
    """
    构造待测计划器

    参数：
        llm: 假 LLM 客户端

    返回：
        LlmTaskPlanner: 待测计划器
    """
    return LlmTaskPlanner(llm)  # type: ignore[arg-type]


def _request() -> AgentRunRequest:
    """
    构造带双意图完整入参的请求

    返回：
        AgentRunRequest: 测试请求
    """
    return AgentRunRequest(
        session_id="s1",
        changed_files=["a.java"],
        case_name="登录失败",
        error_message="请求超时",
    )


class TestLlmTaskPlanner:
    """
    LLM 任务计划测试
    """

    async def test_single_intent_skips_llm(self) -> None:
        """
        单意图无需编排顺序，不调用 LLM
        """
        llm = _FakeLLM('{"tasks": []}')

        plan = await _planner(llm).build([AgentType.RISK_ANALYSIS], _request(), AgentContext())

        assert [task.task_id for task in plan.tasks] == ["risk_analysis-0"]
        assert plan.tasks[0].depends_on == []
        assert llm.prompts == []

    async def test_llm_order_and_deps_applied(self) -> None:
        """
        LLM 校验通过时按其顺序重排并填充 depends_on
        """
        llm = _FakeLLM(
            '{"tasks": ['
            '{"agent_type": "root_cause", "depends_on": []},'
            '{"agent_type": "risk_analysis", "depends_on": ["root_cause"]}'
            "]}"
        )

        plan = await _planner(llm).build(
            [AgentType.RISK_ANALYSIS, AgentType.ROOT_CAUSE], _request(), AgentContext()
        )

        assert [task.task_id for task in plan.tasks] == ["root_cause-1", "risk_analysis-0"]
        assert plan.tasks[0].depends_on == []
        assert plan.tasks[1].depends_on == ["root_cause-1"]

    async def test_llm_none_response_falls_back_to_rule(self) -> None:
        """
        LLM 未启用时降级为规则计划（保持原顺序、无依赖）
        """
        llm = _FakeLLM(response=None)

        plan = await _planner(llm).build(
            [AgentType.RISK_ANALYSIS, AgentType.ROOT_CAUSE], _request(), AgentContext()
        )

        assert [task.task_id for task in plan.tasks] == ["risk_analysis-0", "root_cause-1"]
        assert all(task.depends_on == [] for task in plan.tasks)

    async def test_llm_exception_falls_back_to_rule(self) -> None:
        """
        LLM 调用异常不中断编排，降级为规则计划
        """
        llm = _FakeLLM(error=RuntimeError("boom"))

        plan = await _planner(llm).build(
            [AgentType.RISK_ANALYSIS, AgentType.ROOT_CAUSE], _request(), AgentContext()
        )

        assert [task.task_id for task in plan.tasks] == ["risk_analysis-0", "root_cause-1"]

    async def test_unparseable_output_falls_back_to_rule(self) -> None:
        """
        输出无法解析为 JSON 时降级为规则计划
        """
        llm = _FakeLLM("抱歉，无法规划")

        plan = await _planner(llm).build(
            [AgentType.RISK_ANALYSIS, AgentType.ROOT_CAUSE], _request(), AgentContext()
        )

        assert [task.task_id for task in plan.tasks] == ["risk_analysis-0", "root_cause-1"]

    async def test_unknown_agent_type_falls_back_to_rule(self) -> None:
        """
        LLM 编造能力名时校验不通过，降级为规则计划
        """
        llm = _FakeLLM(
            '{"tasks": ['
            '{"agent_type": "summary", "depends_on": []},'
            '{"agent_type": "risk_analysis", "depends_on": []}'
            "]}"
        )

        plan = await _planner(llm).build(
            [AgentType.RISK_ANALYSIS, AgentType.ROOT_CAUSE], _request(), AgentContext()
        )

        assert [task.task_id for task in plan.tasks] == ["risk_analysis-0", "root_cause-1"]

    async def test_missing_intent_falls_back_to_rule(self) -> None:
        """
        LLM 漏排某个能力时校验不通过，降级为规则计划
        """
        llm = _FakeLLM('{"tasks": [{"agent_type": "risk_analysis", "depends_on": []}]}')

        plan = await _planner(llm).build(
            [AgentType.RISK_ANALYSIS, AgentType.ROOT_CAUSE], _request(), AgentContext()
        )

        assert [task.task_id for task in plan.tasks] == ["risk_analysis-0", "root_cause-1"]

    async def test_duplicate_intent_falls_back_to_rule(self) -> None:
        """
        LLM 重复编排同一能力时校验不通过，降级为规则计划
        """
        llm = _FakeLLM(
            '{"tasks": ['
            '{"agent_type": "risk_analysis", "depends_on": []},'
            '{"agent_type": "risk_analysis", "depends_on": []}'
            "]}"
        )

        plan = await _planner(llm).build(
            [AgentType.RISK_ANALYSIS, AgentType.ROOT_CAUSE], _request(), AgentContext()
        )

        assert [task.task_id for task in plan.tasks] == ["risk_analysis-0", "root_cause-1"]

    async def test_cyclic_deps_falls_back_to_rule(self) -> None:
        """
        依赖成环时校验不通过，降级为规则计划
        """
        llm = _FakeLLM(
            '{"tasks": ['
            '{"agent_type": "risk_analysis", "depends_on": ["root_cause"]},'
            '{"agent_type": "root_cause", "depends_on": ["risk_analysis"]}'
            "]}"
        )

        plan = await _planner(llm).build(
            [AgentType.RISK_ANALYSIS, AgentType.ROOT_CAUSE], _request(), AgentContext()
        )

        assert [task.task_id for task in plan.tasks] == ["risk_analysis-0", "root_cause-1"]
        assert all(task.depends_on == [] for task in plan.tasks)

    async def test_missing_inputs_preserved_after_reorder(self) -> None:
        """
        重排不改变规则计划已判定的缺参标记
        """
        llm = _FakeLLM(
            '{"tasks": ['
            '{"agent_type": "root_cause", "depends_on": []},'
            '{"agent_type": "risk_analysis", "depends_on": ["root_cause"]}'
            "]}"
        )
        request = AgentRunRequest(session_id="s1", case_name="登录失败", error_message="请求超时")

        plan = await _planner(llm).build(
            [AgentType.RISK_ANALYSIS, AgentType.ROOT_CAUSE], request, AgentContext()
        )

        assert plan.tasks[0].missing_inputs == []
        assert plan.tasks[1].missing_inputs == ["changedFiles"]

    async def test_prompt_contains_intents_and_text(self) -> None:
        """
        提示词应包含用户文本与待编排能力
        """
        llm = _FakeLLM(
            '{"tasks": ['
            '{"agent_type": "root_cause", "depends_on": []},'
            '{"agent_type": "risk_analysis", "depends_on": []}'
            "]}"
        )
        request = AgentRunRequest(session_id="s1", text="分析这次变更的风险和根因")

        await _planner(llm).build(
            [AgentType.RISK_ANALYSIS, AgentType.ROOT_CAUSE], request, AgentContext()
        )

        assert "risk_analysis" in llm.prompts[0]
        assert "root_cause" in llm.prompts[0]
        assert "分析这次变更的风险和根因" in llm.prompts[0]
