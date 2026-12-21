package com.dwl.common.enums.code_analysis.impact;

import com.dwl.common.enums.base.CodedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 影响范围条目来源枚举
 * <p>
 * 统一维护自动分析与人工维护条目的来源标识。
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = """
        影响范围条目来源枚举
        
        统一维护自动分析与人工维护条目的来源标识。
        """)
public enum SelectionSource implements CodedEnum {

    /**
     * 自动分析
     */
    AUTO("auto", "自动分析"),
    /**
     * 人工新增或覆盖
     */
    MANUAL("manual", "人工新增或覆盖");

    /**
     * 来源编码
     */
    @Schema(description = "来源编码")
    private final String code;

    /**
     * 来源描述
     */
    @Schema(description = "来源描述")
    private final String description;

    /**
     * 根据编码获取枚举
     *
     * @param code 来源编码
     * @return 匹配的枚举，未找到则为 null
     */
    public static SelectionSource fromCode(String code) {
        return CodedEnum.fromCode(SelectionSource.class, code);
    }

    /**
     * 检查编码是否存在
     *
     * @param code 来源编码
     * @return 是否存在
     */
    public static boolean exists(String code) {
        return CodedEnum.exists(SelectionSource.class, code);
    }
}