"""
变更文件分类工具
只负责按文件后缀/关键字归类，不参与风险评估或摘要生成。

@Author ByDWL
"""

FRONTEND_SUFFIXES = (".vue", ".ts", ".tsx", ".js", ".jsx")
BACKEND_SUFFIXES = (".java",)
DATABASE_KEYWORDS = (".sql", "mapper", "migration")
CONFIG_SUFFIXES = (".yml", ".yaml", ".properties", ".toml")

FRONTEND_AREA = "前端页面"
BACKEND_AREA = "后端接口"
DATABASE_AREA = "数据库表"
CONFIG_AREA = "配置"


def classify_changed_files(changed_files: list[str]) -> list[str]:
    """
    按前端/后端/数据库/配置对变更文件分类

    参数：
        changed_files: 变更文件路径列表

    返回：
        list[str]: 受影响区域列表
    """
    lowered = [path.lower() for path in changed_files]
    areas: list[str] = []

    if any(path.endswith(FRONTEND_SUFFIXES) for path in lowered):
        areas.append(FRONTEND_AREA)
    if any(path.endswith(BACKEND_SUFFIXES) for path in lowered):
        areas.append(BACKEND_AREA)
    if any(keyword in path for path in lowered for keyword in DATABASE_KEYWORDS):
        areas.append(DATABASE_AREA)
    if any(path.endswith(CONFIG_SUFFIXES) for path in lowered):
        areas.append(CONFIG_AREA)

    return areas
