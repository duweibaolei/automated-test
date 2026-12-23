"""
规则用例生成分析器
只负责确定性骨架用例：页面加载验证，有需求时追加业务分支、边界与异常路径验证。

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
        normalized_requirement = requirement.strip() if requirement else ""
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

        if normalized_requirement:
            test_cases.append(
                GeneratedTestCase(
                    name="主流程与业务分支验证",
                    steps=[
                        TestStep(action="navigate", target=page_url, value=""),
                        TestStep(action="verify", target="requirement", value=normalized_requirement),
                    ],
                    assertions=[f"满足主流程与业务分支要求：{normalized_requirement}"],
                )
            )
            test_cases.append(
                GeneratedTestCase(
                    name="参数边界条件验证",
                    steps=[
                        TestStep(action="navigate", target=page_url, value=""),
                        TestStep(action="input", target="页面输入项", value="空值、超长、特殊字符、非法格式、临界值"),
                        TestStep(action="verify", target="参数校验", value="边界输入按预期校验"),
                    ],
                    assertions=["空值、超长、特殊字符、非法格式与临界值均有明确校验结果"],
                )
            )
            test_cases.append(
                GeneratedTestCase(
                    name="异常处理路径验证",
                    steps=[
                        TestStep(action="navigate", target=page_url, value=""),
                        TestStep(action="verify", target="异常处理", value="接口失败、校验失败、无权限、重复操作"),
                    ],
                    assertions=["接口失败、校验失败、无权限与重复操作均展示可验证的异常处理结果"],
                )
            )

        return CaseGenerationResult(
            page_url=page_url,
            test_cases=test_cases,
        )
