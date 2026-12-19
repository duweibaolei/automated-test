package com.dwl.common.enums.quality;

import com.dwl.common.enums.base.CodedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 测试报告类型枚举
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = "测试报告类型枚举")
public enum ReportType implements CodedEnum {

    /**
     * 任务报告
     */
    TASK("task", "任务报告"),

    /**
     * 链路报告
     */
    LINK("link", "链路报告"),

    /**
     * 变更报告
     */
    CHANGE("change", "变更报告");

    /**
     * 类型编码
     */
    private final String code;

    /**
     * 描述
     */
    private final String description;

    /**
     * 根据编码获取枚举
     *
     * @param code 编码
     * @return ReportType 枚举，若未找到则为 null
     */
    public static ReportType fromCode(String code) {
        return CodedEnum.fromCode(ReportType.class, code);
    }

    /**
     * 检查编码是否存在
     *
     * @param code 编码
     * @return 是否存在
     */
    public static boolean exists(String code) {
        return CodedEnum.exists(ReportType.class, code);
    }

}
