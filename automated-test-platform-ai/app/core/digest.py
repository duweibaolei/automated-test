"""
通用摘要工具

@Author ByDWL
"""

import hashlib


def sha256_text(text: str) -> str:
    """
    计算 UTF-8 文本的 SHA-256 小写十六进制摘要

    参数：
        text: 原始文本

    返回：
        str: 小写十六进制摘要
    """
    return hashlib.sha256(text.encode("utf-8")).hexdigest()
