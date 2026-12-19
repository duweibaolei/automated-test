"""
文档切分测试

@Author ByDWL
"""

import itertools

import pytest

from app.services.knowledge.chunking import split_into_chunks


class TestSplitIntoChunks:
    """
    文档切分测试
    """

    def test_short_content_returns_single_chunk(self) -> None:
        """
        短文本应返回单个切片
        """
        assert split_into_chunks("登录模块说明", 800, 100) == ["登录模块说明"]

    def test_whitespace_only_returns_empty(self) -> None:
        """
        纯空白应返回空列表
        """
        assert split_into_chunks("  \n\t  ", 800, 100) == []

    def test_exact_boundary_returns_single_chunk(self) -> None:
        """
        长度等于上限时应只有一个切片
        """
        content = "测" * 10
        assert split_into_chunks(content, 10, 2) == [content]

    def test_long_content_is_bounded_and_covers_tail(self) -> None:
        """
        长文本每片不超过上限且覆盖到结尾
        """
        content = "第一段说明。\n" + "测" * 3000
        chunks = split_into_chunks(content, 800, 100)

        assert len(chunks) >= 3
        assert all(0 < len(chunk) <= 800 for chunk in chunks)
        assert chunks[-1].endswith("测")

    def test_adjacent_chunks_overlap(self) -> None:
        """
        相邻切片应保留重叠
        """
        content = "".join(f"{index:04d}" for index in range(500))
        chunks = split_into_chunks(content, 800, 100)

        assert len(chunks) >= 2
        for previous, current in itertools.pairwise(chunks):
            assert previous[-20:] in current or current in previous or len(current) < 800

    def test_invalid_overlap_raises(self) -> None:
        """
        重叠不小于上限时应报错
        """
        with pytest.raises(ValueError):
            split_into_chunks("内容", 100, 100)
