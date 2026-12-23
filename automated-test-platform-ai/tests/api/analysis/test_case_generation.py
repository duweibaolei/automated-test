"""
用例生成接口测试

@Author ByDWL
"""

from httpx import AsyncClient


class TestCaseGeneration:
    """
    用例生成接口测试
    """

    async def test_generates_camel_case_test_cases(self, client: AsyncClient) -> None:
        """
        用例接口应返回 camelCase 用例结构
        """
        response = await client.post(
            "/api/case-generation",
            json={
                "pageUrl": "https://example.com/login",
                "pageDescription": "用户登录页面，包含用户名、密码输入框和登录按钮",
                "requirement": "验证正确账号可以登录成功",
            },
        )
        assert response.status_code == 200

        data = response.json()["data"]
        assert data["pageUrl"] == "https://example.com/login"
        assert len(data["testCases"]) == 4
        assert data["source"] == "heuristic"

        first_case = data["testCases"][0]
        assert first_case["name"]
        assert first_case["assertions"]
        assert first_case["steps"][0]["action"] == "navigate"
        assert all(case["steps"] and case["assertions"] for case in data["testCases"])
        assert "test_cases" not in data

    async def test_requires_page_fields(self, client: AsyncClient) -> None:
        """
        缺少页面字段应校验失败
        """
        response = await client.post("/api/case-generation", json={})
        assert response.status_code == 422
        body = response.json()
        assert body["code"] == 422
        assert "请求参数校验失败" in body["message"]
        assert body["data"] is None
