package com.dwl.common.enums.quality.report;

import com.dwl.common.enums.base.CodedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 业务链路分析状态枚举
 * <p>
 * 统一维护链路通过率分析结果的状态编码及业务含义。
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = """
        业务链路分析状态枚举
        
        统一维护链路通过率分析结果的状态编码及业务含义。
        """)
public enum LinkAnalysisStatus implements CodedEnum {

    /**
     * 通过
     */
    PASSED("passed", "通过"),
    /**
     * 告警
     */
    WARNING("warning", "告警"),
    /**
     * 失败
     */
    FAILED("failed", "失败");

    /**
     * 状态编码
     */
    @Schema(description = "状态编码")
    private final String code;

    /**
     * 状态描述
     */
    @Schema(description = "状态描述")
    private final String description;

    /**
     * 根据编码获取枚举
     *
     * @param code 状态编码
     * @return 匹配的枚举，未找到则为 null
     */
    public static LinkAnalysisStatus fromCode(String code) {
        return CodedEnum.fromCode(LinkAnalysisStatus.class, code);
    }

    /**
     * 检查编码是否存在
     *
     * @param code 状态编码
     * @return 是否存在
     */
    public static boolean exists(String code) {
        return CodedEnum.exists(LinkAnalysisStatus.class, code);
    }
}