"""
文档切分
按字符窗口切分，优先在空行、换行与句末切，避免把句子截断。

@Author ByDWL
"""

from app.core.constants.knowledge import (
    DEFAULT_KNOWLEDGE_CHUNK_MAX_CHARS,
    DEFAULT_KNOWLEDGE_CHUNK_OVERLAP,
)

DEFAULT_MAX_CHARS = DEFAULT_KNOWLEDGE_CHUNK_MAX_CHARS
DEFAULT_OVERLAP = DEFAULT_KNOWLEDGE_CHUNK_OVERLAP

_BREAK_PREFERENCES = ("\n\n", "\n", "。")


def split_into_chunks(
    content: str,
    max_chars: int = DEFAULT_MAX_CHARS,
    overlap: int = DEFAULT_OVERLAP,
) -> list[str]:
    """
    切分文档正文
    切片长度不超过 max_chars，相邻切片保留 overlap 个字符的重叠；
    空白切片被丢弃，输入全为空白时返回空列表。

    参数：
        content: 文档正文
        max_chars: 单切片最大字符数
        overlap: 相邻切片重叠字符数

    返回：
        list[str]: 切片列表

    异常：
        ValueError: 参数非法
    """
    if max_chars <= 0:
        raise ValueError("max_chars 必须为正数")
    if overlap < 0 or overlap >= max_chars:
        raise ValueError("overlap 必须满足 0 <= overlap < max_chars")

    if not content.strip():
        return []

    total = len(content)
    chunks: list[str] = []
    start = 0

    while start < total:
        hard_end = min(start + max_chars, total)
        end = hard_end if hard_end >= total else _find_cut(content, start, hard_end, max_chars)
        piece = content[start:end].strip()
        if piece:
            chunks.append(piece)
        if end >= total:
            break
        start = max(end - overlap, start + 1)

    return chunks


def _find_cut(content: str, start: int, hard_end: int, max_chars: int) -> int:
    """
    在窗口内寻找更自然的切分点
    只在窗口后半段寻找分隔符，避免切片过短；找不到时退回硬切。

    参数：
        content: 文档正文
        start: 窗口起点
        hard_end: 窗口终点
        max_chars: 单切片最大字符数

    返回：
        int: 切分位置
    """
    min_end = start + max_chars // 2
    window = content[start:hard_end]
    for separator in _BREAK_PREFERENCES:
        offset = window.rfind(separator)
        if offset >= 0 and start + offset + len(separator) >= min_end:
            return start + offset + len(separator)
    return hard_end
