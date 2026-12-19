"""
指代识别
识别「它 / 这次 / 继续」这类指代表达，供意图识别复用上次意图与入参；
只做保守的标记匹配，不猜语义。

@Author ByDWL
"""

"""
指代标记（命中任一即视为指代表达）
"""
REFERENCE_MARKERS: tuple[str, ...] = (
    "它",
    "这个",
    "这次",
    "此次",
    "该问题",
    "该用例",
    "该变更",
    "上述",
    "上面",
    "刚才",
    "继续",
    "再分析",
    "同样",
    "还是",
    "那个",
)


def has_reference(text: str) -> bool:
    """
    判断文本是否包含指代表达

    参数：
        text: 用户输入

    返回：
        bool: 是否包含指代
    """
    normalized = text.strip().lower()
    return bool(normalized) and any(marker in normalized for marker in REFERENCE_MARKERS)
