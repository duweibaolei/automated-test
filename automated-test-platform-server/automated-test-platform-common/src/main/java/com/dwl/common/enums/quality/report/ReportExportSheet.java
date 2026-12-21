package com.dwl.common.enums.quality.report;

import com.dwl.common.enums.base.CodedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 报告导出工作表枚举
 * <p>
 * 统一维护报告导出工作簿中的工作表名称与业务含义。
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = """
        报告导出工作表枚举
        
        统一维护报告导出工作簿中的工作表名称与业务含义。
        """)
public enum ReportExportSheet implements CodedEnum {

    /**
     * 报告概览
     */
    SUMMARY("报告概览", "报告概览工作表"),
    /**
     * 失败用例
     */
    FAILED_CASE("失败用例", "失败用例工作表"),
    /**
     * 质量趋势
     */
    TREND("质量趋势", "质量趋势工作表");

    /**
     * 工作表名称
     */
    @Schema(description = "工作表名称")
    private final String code;

    /**
     * 工作表描述
     */
    @Schema(description = "工作表描述")
    private final String description;

    /**
     * 根据工作表名称获取枚举
     *
     * @param code 工作表名称
     * @return 匹配的枚举，未找到则为 null
     */
    public static ReportExportSheet fromCode(String code) {
        return CodedEnum.fromCode(ReportExportSheet.class, code);
    }

    /**
     * 检查工作表名称是否存在
     *
     * @param code 工作表名称
     * @return 是否存在
     */
    public static boolean exists(String code) {
        return CodedEnum.exists(ReportExportSheet.class, code);
    }
}