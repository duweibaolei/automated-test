"""
JSON 提取工具测试

@Author ByDWL
"""

from app.utils.json_extract import extract_json_object


class TestExtractJsonObject:
    """
    JSON 提取工具测试
    """

    def test_extracts_plain_json(self) -> None:
        """
        应解析纯 JSON
        """
        assert extract_json_object('{"risk_level": "high"}') == {"risk_level": "high"}

    def test_strips_markdown_code_fence(self) -> None:
        """
        应剥离 Markdown 代码围栏
        """
        raw = '```json\n{"summary": "ok"}\n```'
        assert extract_json_object(raw) == {"summary": "ok"}

    def test_returns_none_for_invalid_json(self) -> None:
        """
        非法 JSON 应返回 None
        """
        assert extract_json_object("not a json object") is None

    def test_returns_none_for_non_object_json(self) -> None:
        """
        非对象 JSON 应返回 None
        """
        assert extract_json_object("[1, 2, 3]") is None
