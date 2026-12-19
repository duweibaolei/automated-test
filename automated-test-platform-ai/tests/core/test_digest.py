"""
摘要工具测试

@Author ByDWL
"""

from app.core.digest import sha256_text


def test_sha256_text_supports_chinese() -> None:
    """验证中文 UTF-8 摘要向量"""
    assert sha256_text("abc") == "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
    assert sha256_text("中文") == "72726d8818f693066ceb69afa364218b692e62ea92b385782363780f47529c21"
