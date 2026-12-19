"""
变更文件分类工具测试

@Author ByDWL
"""

from app.utils.file_classifier import (
    BACKEND_AREA,
    CONFIG_AREA,
    DATABASE_AREA,
    FRONTEND_AREA,
    classify_changed_files,
)


class TestClassifyChangedFiles:
    """
    变更文件分类工具测试
    """

    def test_classifies_mixed_files(self) -> None:
        """
        应识别前端/后端/数据库/配置四类
        """
        files = [
            "src/views/login/index.vue",
            "src/main/java/com/dwl/UserService.java",
            "src/main/resources/mapper/UserMapper.xml",
            "src/main/resources/application.yml",
        ]

        areas = classify_changed_files(files)

        assert areas == [FRONTEND_AREA, BACKEND_AREA, DATABASE_AREA, CONFIG_AREA]

    def test_returns_empty_for_unknown_files(self) -> None:
        """
        未知类型不应产生区域
        """
        assert classify_changed_files(["README.txt"]) == []
