package com.dwl.common.enums.code_analysis.risk;

import com.dwl.common.enums.base.CodedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 风险因素枚举
 * <p>
 * 统一维护风险评分因素编码、展示名称与计分含义。
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = """
        风险因素枚举
        
        统一维护风险评分因素编码、展示名称与计分含义。
        """)
public enum RiskFactor implements CodedEnum {

    /**
     * 风险等级
     */
    RISK_LEVEL("RISK_LEVEL", "风险等级", "生效风险等级对应的基础分"),
    /**
     * 风险等级来源
     */
    RISK_SOURCE("RISK_SOURCE", "风险等级来源", "风险等级由规则计算或人工指定"),
    /**
     * 人工调整风险等级
     */
    MANUAL_ADJUSTED("MANUAL_ADJUSTED", "人工调整风险等级", "人工调整风险等级及原因"),
    /**
     * 变更规模未知
     */
    CHANGE_SCALE_UNKNOWN("CHANGE_SCALE_UNKNOWN", "变更规模未知", "无法获取真实 diff 统计时规模分按 0 计"),
    /**
     * 变更规模
     */
    CHANGE_SCALE("CHANGE_SCALE", "变更规模", "按变更文件数计分"),
    /**
     * 代码改动量
     */
    CHURN("CODE_CHURN", "代码改动量", "按代码新增与删除行数计分"),
    /**
     * 影响范围
     */
    AFFECTED_SCOPE("AFFECTED_SCOPE", "影响范围", "按受影响范围数量计分"),
    /**
     * 受影响用例
     */
    AFFECTED_CASE("AFFECTED_CASE", "受影响用例", "按受影响用例数量计分");

    /**
     * 因素编码
     */
    @Schema(description = "因素编码")
    private final String code;

    /**
     * 因素名称
     */
    @Schema(description = "因素名称")
    private final String name;

    /**
     * 因素说明
     */
    @Schema(description = "因素说明")
    private final String description;

    /**
     * 根据编码获取枚举
     *
     * @param code 因素编码
     * @return 匹配的枚举，未找到则为 null
     */
    public static RiskFactor fromCode(String code) {
        return CodedEnum.fromCode(RiskFactor.class, code);
    }

    /**
     * 检查编码是否存在
     *
     * @param code 因素编码
     * @return 是否存在
     */
    public static boolean exists(String code) {
        return CodedEnum.exists(RiskFactor.class, code);
    }
}