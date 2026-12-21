package com.dwl.common.enums.quality.report;

import com.dwl.common.constant.quality.QualityConstant;
import com.dwl.common.enums.base.CodedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 报告导出目标枚举
 * <p>
 * 统一维护报告导出动作的目标对象编码与业务含义。
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = """
        报告导出目标枚举
        
        统一维护报告导出动作的目标对象编码与业务含义。
        """)
public enum ReportExportTarget implements CodedEnum {

    /**
     * 报告
     */
    REPORT(QualityConstant.EXPORT_TARGET_REPORT, "报告"),
    /**
     * 趋势
     */
    TREND(QualityConstant.EXPORT_TARGET_TREND, "趋势");

    /**
     * 导出目标编码
     */
    @Schema(description = "导出目标编码")
    private final String code;

    /**
     * 导出目标描述
     */
    @Schema(description = "导出目标描述")
    private final String description;

    /**
     * 根据编码获取枚举
     *
     * @param code 导出目标编码
     * @return 匹配的枚举，未找到则为 null
     */
    public static ReportExportTarget fromCode(String code) {
        return CodedEnum.fromCode(ReportExportTarget.class, code);
    }

    /**
     * 检查编码是否存在
     *
     * @param code 导出目标编码
     * @return 是否存在
     */
    public static boolean exists(String code) {
        return CodedEnum.exists(ReportExportTarget.class, code);
    }
}