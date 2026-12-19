package com.dwl.common.util.digest;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 摘要工具测试
 *
 * @Author ByDWL
 */
class DigestUtilsTest {

    @Test
    void shouldProduceLowercaseSha256Hex() {
        assertThat(DigestUtils.sha256Hex("abc"))
                .isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
        assertThat(DigestUtils.sha256Hex("中文"))
                .isEqualTo("72726d8818f693066ceb69afa364218b692e62ea92b385782363780f47529c21");
    }

    @Test
    void shouldTreatNullAsEmptyText() {
        assertThat(DigestUtils.sha256Hex(null)).isEqualTo(DigestUtils.sha256Hex(""));
    }
}
