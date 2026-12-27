"""
任务计划生成测试
<p>
覆盖单意图、多意图、必填项判定、上下文补槽与去重。
</p>

@Author ByDWL
"""

from app.agents.contracts.context import AgentContext
from app.agents.contracts.enums.agent_type import AgentType
from app.agents.contracts.input.request import AgentRunRequest
from app.agents.contracts.tasks.case_generation import CaseGenerationTaskInput
from app.agents.contracts.tasks.risk import RiskTaskInput
from app.agents.contracts.tasks.root_cause import RootCauseTaskInput
from app.agents.master.planning.planner import build_plan


class TestBuildPlan:
    """
    任务计划测试
    """

    def test_single_intent_builds_one_task(self) -> None:
        """
        单意图只生成一个任务
        """
        request = AgentRunRequest(session_id="s1", changed_files=["a.java"])
        plan = build_plan([AgentType.RISK_ANALYSIS], request, AgentContext(session_id="s1"))

        assert len(plan.tasks) == 1
        task = plan.tasks[0]
        assert task.task_id == "risk_analysis-0"
        assert task.agent_type is AgentType.RISK_ANALYSIS
        assert isinstance(task.inputs, RiskTaskInput)
        assert task.inputs.changed_files == ["a.java"]
        assert task.missing_inputs == []

    def test_duplicate_intents_are_deduplicated(self) -> None:
        """
        重复意图只保留一个任务
        """
        request = AgentRunRequest(changed_files=["a.java"])
        plan = build_plan(
            [AgentType.SUMMARY, AgentType.SUMMARY],
            request,
            AgentContext(),
        )

        assert [task.task_id for task in plan.tasks] == ["summary-0"]

    def test_root_cause_requires_case_name_and_error_message(self) -> None:
        """
        根因必填项与 service 签名一致：用例名与错误信息必填，日志可选
        """
        request = AgentRunRequest(case_name="登录失败", execution_log="stack...")
        plan = build_plan([AgentType.ROOT_CAUSE], request, AgentContext())

        task = plan.tasks[0]
        assert isinstance(task.inputs, RootCauseTaskInput)
        assert task.inputs.execution_log == "stack..."
        assert task.missing_inputs == ["errorMessage"]

    def test_case_generation_requires_page_fields(self) -> None:
        """
        用例生成缺页面字段时标记缺失
        """
        request = AgentRunRequest(page_url="https://example.com/login")
        plan = build_plan([AgentType.CASE_GENERATION], request, AgentContext())

        task = plan.tasks[0]
        assert isinstance(task.inputs, CaseGenerationTaskInput)
        assert task.missing_inputs == ["pageDescription"]

    def test_context_fills_changed_files(self) -> None:
        """
        本次缺变更文件时应从上下文补槽
        """
        request = AgentRunRequest()
        context = AgentContext(session_id="s1", last_inputs={"changedFiles": ["b.java"]})
        plan = build_plan([AgentType.RISK_ANALYSIS], request, context)

        task = plan.tasks[0]
        assert isinstance(task.inputs, RiskTaskInput)
        assert task.inputs.changed_files == ["b.java"]
        assert task.missing_inputs == []

    def test_multi_intent_keeps_order(self) -> None:
        """
        多意图按输入顺序生成任务
        """
        request = AgentRunRequest(changed_files=["a.java"], case_name="用例", error_message="报错")
        plan = build_plan(
            [AgentType.ROOT_CAUSE, AgentType.RISK_ANALYSIS],
            request,
            AgentContext(),
        )

        assert [task.agent_type for task in plan.tasks] == [AgentType.ROOT_CAUSE, AgentType.RISK_ANALYSIS]
        assert [task.task_id for task in plan.tasks] == ["root_cause-0", "risk_analysis-1"]

    def test_context_fills_root_cause_fields(self) -> None:
        """
        多轮追问缺根因入参时沿用上次已解析入参
        """
        context = AgentContext(
            session_id="s1",
            last_inputs={
                "caseName": "登录失败",
                "errorMessage": "请求超时",
                "executionLog": "stack...",
            },
            last_intents=[AgentType.ROOT_CAUSE],
        )

        plan = build_plan([AgentType.ROOT_CAUSE], AgentRunRequest(session_id="s1"), context)

        task = plan.tasks[0]
        assert isinstance(task.inputs, RootCauseTaskInput)
        assert task.inputs.case_name == "登录失败"
        assert task.inputs.error_message == "请求超时"
        assert task.inputs.execution_log == "stack..."
        assert task.missing_inputs == []

    def test_explicit_values_override_context(self) -> None:
        """
        本次显式入参优先于上下文
        """
        context = AgentContext(
            session_id="s1",
            last_inputs={"caseName": "旧用例", "errorMessage": "旧错误"},
        )
        request = AgentRunRequest(case_name="新用例")

        plan = build_plan([AgentType.ROOT_CAUSE], request, context)

        task = plan.tasks[0]
        assert isinstance(task.inputs, RootCauseTaskInput)
        assert task.inputs.case_name == "新用例"
        assert task.inputs.error_message == "旧错误"

    def test_context_fills_case_generation_fields(self) -> None:
        """
        用例生成缺字段时从上下文补槽
        """
        context = AgentContext(
            session_id="s1",
            last_inputs={
                "pageUrl": "https://example.com/login",
                "pageDescription": "登录页",
                "requirement": "旧需求",
            },
            last_intents=[AgentType.CASE_GENERATION],
        )
        request = AgentRunRequest(requirement="新需求")

        plan = build_plan([AgentType.CASE_GENERATION], request, context)

        task = plan.tasks[0]
        assert isinstance(task.inputs, CaseGenerationTaskInput)
        assert task.inputs.page_url == "https://example.com/login"
        assert task.inputs.page_description == "登录页"
        assert task.inputs.requirement == "新需求"
        assert task.missing_inputs == []
