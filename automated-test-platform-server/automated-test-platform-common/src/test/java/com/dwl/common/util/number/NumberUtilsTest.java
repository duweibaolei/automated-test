package com.dwl.common.util.number;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 数值工具测试
 *
 * @Author ByDWL
 */
class NumberUtilsTest {

    @Test
    void shouldOnlyNormalizeNullValues() {
        assertThat(NumberUtils.nullToZero((Integer) null)).isZero();
        assertThat(NumberUtils.nullToZero(-1)).isEqualTo(-1);
        assertThat(NumberUtils.nullToZero((Long) null)).isZero();
        assertThat(NumberUtils.nullToZero(12L)).isEqualTo(12L);
    }
}
