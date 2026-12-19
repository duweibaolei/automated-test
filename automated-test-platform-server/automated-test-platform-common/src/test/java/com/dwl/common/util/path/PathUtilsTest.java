package com.dwl.common.util.path;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 路径文本工具测试
 *
 * @Author ByDWL
 */
class PathUtilsTest {

    @Test
    void shouldNormalizeOnlyPathSeparators() {
        assertThat(PathUtils.normalizeSeparators("src\\main\\java")).isEqualTo("src/main/java");
        assertThat(PathUtils.normalizeSeparators("src/main/java")).isEqualTo("src/main/java");
        assertThat(PathUtils.normalizeSeparators(null)).isNull();
    }
}
