package com.dwl.common.enums.execution.warning;

import com.dwl.common.enums.base.CodedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 执行告警类型枚举
 * <p>
 * 统一维护执行调度与数据集解析过程中产生的告警编码及业务含义。
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = """
        执行告警类型枚举
        
        统一维护执行调度与数据集解析过程中产生的告警编码及业务含义。
        """)
public enum ExecutionWarningType implements CodedEnum {

    /**
     * 一个用例关联了多个数据集
     */
    MULTIPLE_DATA_SETS("multiple_data_sets", "一个用例关联了多个数据集"),
    /**
     * 用例关联的数据集不存在
     */
    DATA_SET_MISSING("data_set_missing", "用例关联的数据集不存在"),
    /**
     * 数据集内容不是合法 JSON
     */
    DATA_SET_INVALID_JSON("data_set_invalid_json", "数据集内容不是合法 JSON"),
    /**
     * 用例环境回退告警
     */
    CASE_ENV_FALLBACK("case_env_fallback", "用例环境回退告警");

    /**
     * 告警类型编码
     */
    @Schema(description = "告警类型编码")
    private final String code;

    /**
     * 告警类型描述
     */
    @Schema(description = "告警类型描述")
    private final String description;

    /**
     * 根据编码获取枚举
     *
     * @param code 告警类型编码
     * @return 匹配的枚举，未找到则为 null
     */
    public static ExecutionWarningType fromCode(String code) {
        return CodedEnum.fromCode(ExecutionWarningType.class, code);
    }

    /**
     * 检查编码是否存在
     *
     * @param code 告警类型编码
     * @return 是否存在
     */
    public static boolean exists(String code) {
        return CodedEnum.exists(ExecutionWarningType.class, code);
    }
}