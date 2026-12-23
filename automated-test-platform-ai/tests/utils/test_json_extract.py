"""
JSON 提取工具测试

@Author ByDWL
"""

from app.utils.json_extract import extract_json_object, extract_json_value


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

    def test_ignores_trailing_text_with_braces(self) -> None:
        """
        JSON 后带含花括号的说明文字时应正常提取
        """
        raw = '{"summary": "ok"}\n备注：{仅供参考}'
        assert extract_json_object(raw) == {"summary": "ok"}

    def test_ignores_think_block_with_braces(self) -> None:
        """
        think 块内含花括号时应跳过并提取后续 JSON
        """
        raw = '<think>示例 {x}</think>\n{"summary": "ok"}'
        assert extract_json_object(raw) == {"summary": "ok"}

    def test_extracts_first_of_multiple_json_objects(self) -> None:
        """
        多个 JSON 对象拼接时应返回首个合法对象
        """
        raw = '{"summary": "ok"}{"extra": "ignored"}'
        assert extract_json_object(raw) == {"summary": "ok"}

    def test_returns_none_for_truncated_json(self) -> None:
        """
        截断 JSON 应返回 None
        """
        assert extract_json_object('{"summary": "ok"') is None

    def test_extracts_json_after_explanation_and_fence(self) -> None:
        """
        JSON 前后带说明文字与代码围栏时应正常提取
        """
        raw = '以下是结果：\n```json\n{"summary": "ok"}\n```\n请查收。'
        assert extract_json_object(raw) == {"summary": "ok"}

    def test_extracts_top_level_array(self) -> None:
        """
        通用载荷提取应支持顶层 JSON 数组
        """
        raw = '```json\n[{"name": "用例1"}, {"name": "用例2"}]\n```'
        assert extract_json_value(raw) == [{"name": "用例1"}, {"name": "用例2"}]

    def test_value_returns_none_for_invalid_json(self) -> None:
        """
        非法 JSON 的通用载荷提取应返回 None
        """
        assert extract_json_value("not a json value") is None
