package com.dwl.common.util;

import io.swagger.v3.oas.annotations.media.Schema;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 字符串工具测试
 *
 * @Author ByDWL
 */
@Schema(description = "字符串工具测试")
class StringUtilsTest {

    /**
     * 验证 isNullOrEmpty 同时覆盖 null、空串和纯空白串
     */
    @Test
    void shouldDistinguishEmptyAndBlankText() {
        assertThat(StringUtils.isNullOrEmpty(null)).isTrue();
        assertThat(StringUtils.isNullOrEmpty("")).isTrue();
        assertThat(StringUtils.isNullOrEmpty(" ")).isTrue();
        assertThat(StringUtils.isNullOrEmpty(" 用户 ")).isFalse();
        assertThat(StringUtils.isNotNull(" 用户 ")).isTrue();
        assertThat(StringUtils.isNotNull(" ")).isFalse();
    }
}
