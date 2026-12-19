package com.dwl.common.util.text;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 文本工具测试
 *
 * @Author ByDWL
 */
class TextUtilsTest {

    @Test
    void shouldKeepNullEmptyAndTrimSemanticsSeparate() {
        assertThat(TextUtils.nullToEmpty(null)).isEmpty();
        assertThat(TextUtils.nullToEmpty("  ")).isEqualTo("  ");
        assertThat(TextUtils.firstNonBlankOrEmpty(null, " ", " 值 ")).isEqualTo(" 值 ");
        assertThat(TextUtils.firstNonBlankOrEmpty(null, " ")).isEmpty();
        assertThat(TextUtils.firstNonBlankTrimmed(null, " ", " 值 ")).isEqualTo("值");
        assertThat(TextUtils.firstNonBlankTrimmed(null, " ")).isNull();
    }

    @Test
    void shouldTruncateWithoutChangingNullAndWhitespaceBehavior() {
        assertThat(TextUtils.truncate("abcdef", 3)).isEqualTo("abc");
        assertThat(TextUtils.truncate("abc", 3)).isEqualTo("abc");
        assertThat(TextUtils.truncate(null, 3)).isNull();
        assertThat(TextUtils.trimAndTruncate("  abcdef  ", 4)).isEqualTo("abcd");
        assertThat(TextUtils.trimAndTruncate(null, 4)).isNull();
    }
}
