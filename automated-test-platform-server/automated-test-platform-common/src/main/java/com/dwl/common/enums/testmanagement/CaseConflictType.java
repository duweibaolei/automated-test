package com.dwl.common.enums.testmanagement;

import com.dwl.common.enums.SourceType;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 用例冲突类型枚举
 *
 * @Author ByDWL
 */
@Schema(description = "用例冲突类型枚举")
public enum CaseConflictType {

    /**
     * 无冲突
     */
    NONE,

    /**
     * 与已有的自动生成用例同名
     */
    DUPLICATE_AUTO,

    /**
     * 与人工参与维护的用例同名，草稿仅作建议更新
     */
    SUGGEST_UPDATE;

    /**
     * 根据已有用例来源解析冲突类型
     *
     * @param source 已有用例来源编码，调用前需确认用例存在
     * @return 人工维护来源返回 SUGGEST_UPDATE，其余来源返回 DUPLICATE_AUTO
     */
    public static CaseConflictType fromExistingSource(String source) {
        if (SourceType.isHumanMaintained(source)) {
            return SUGGEST_UPDATE;
        }
        return DUPLICATE_AUTO;
    }

}
