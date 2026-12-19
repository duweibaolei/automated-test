package com.dwl.common.enums.testmanagement;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 用例冲突类型测试
 *
 * @Author ByDWL
 */
class CaseConflictTypeTest {

    /**
     * 人工、混合与导入来源应建议更新
     */
    @Test
    void shouldSuggestUpdateForHumanMaintainedSources() {
        assertThat(CaseConflictType.fromExistingSource("manual"))
                .isEqualTo(CaseConflictType.SUGGEST_UPDATE);
        assertThat(CaseConflictType.fromExistingSource("hybrid"))
                .isEqualTo(CaseConflictType.SUGGEST_UPDATE);
        assertThat(CaseConflictType.fromExistingSource("imported"))
                .isEqualTo(CaseConflictType.SUGGEST_UPDATE);
    }

    /**
     * 自动来源、空值与未知来源应按重复自动用例处理
     */
    @Test
    void shouldDuplicateAutoForOtherSources() {
        assertThat(CaseConflictType.fromExistingSource("auto"))
                .isEqualTo(CaseConflictType.DUPLICATE_AUTO);
        assertThat(CaseConflictType.fromExistingSource(null))
                .isEqualTo(CaseConflictType.DUPLICATE_AUTO);
    }
}
