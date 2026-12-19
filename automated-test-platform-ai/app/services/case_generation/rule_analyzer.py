"""
规则用例生成分析器
只负责确定性骨架用例：页面加载验证，有需求时追加需求场景验证。

@Author ByDWL
"""

from app.models.case_generation.result import CaseGenerationResult
from app.models.case_generation.test_case import GeneratedTestCase
from app.models.case_generation.test_step import TestStep


class CaseGenerationRuleAnalyzer:
    """
    规则用例生成分析器
    """

    def generate(
        self,
        page_url: str,
        page_description: str,
        requirement: str,
    ) -> CaseGenerationResult:
        """
        使用确定性规则生成骨架用例

        参数：
            page_url: 页面URL
            page_description: 页面描述
            requirement: 测试需求

        返回：
            CaseGenerationResult: 用例生成结果
        """
        test_cases = [
            GeneratedTestCase(
                name="页面加载验证",
                steps=[
                    TestStep(action="navigate", target=page_url, value=""),
                    TestStep(action="verify", target="page", value=page_description),
                ],
                assertions=[f"页面可正常打开：{page_description}"],
            )
        ]

        if requirement:
            test_cases.append(
                GeneratedTestCase(
                    name="需求场景验证",
                    steps=[
                        TestStep(action="navigate", target=page_url, value=""),
                        TestStep(action="verify", target="requirement", value=requirement),
                    ],
                    assertions=[f"满足测试需求：{requirement}"],
                )
            )

        return CaseGenerationResult(
            page_url=page_url,
            test_cases=test_cases,
        )
