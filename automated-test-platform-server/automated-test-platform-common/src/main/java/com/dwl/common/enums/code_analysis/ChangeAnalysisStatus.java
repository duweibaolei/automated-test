package com.dwl.common.enums.code_analysis;

import com.dwl.common.enums.base.CodedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 变更分析状态枚举
 *
 * @Author ByDWL
 */
@AllArgsConstructor
@Getter
@Schema(description = "变更分析状态枚举")
public enum ChangeAnalysisStatus implements CodedEnum {

    /**
     * 待执行
     */
    PENDING("pending", "待执行"),

    /**
     * 分析中
     */
    RUNNING("running", "分析中"),

    /**
     * 已完成
     */
    COMPLETED("completed", "已完成"),

    /**
     * 失败
     */
    FAILED("failed", "失败");

    /**
     * 状态编码
     */
    private final String code;

    /**
     * 状态描述
     */
    private final String description;

    /**
     * 根据编码获取枚举
     *
     * @param code 编码
     * @return ChangeAnalysisStatus 枚举，若未找到则为 null
     */
    public static ChangeAnalysisStatus fromCode(String code) {
        return CodedEnum.fromCode(ChangeAnalysisStatus.class, code);
    }

    /**
     * 检查编码是否存在
     *
     * @param code 编码
     * @return 是否存在
     */
    public static boolean exists(String code) {
        return CodedEnum.exists(ChangeAnalysisStatus.class, code);
    }

}
