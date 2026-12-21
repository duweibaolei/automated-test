package com.dwl.common.enums.action;

import com.dwl.common.enums.base.CodedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 接口动作关联对象类型枚举
 * <p>
 * 统一维护用例关联维护动作的目标对象编码与业务含义，枚举直接持有编码值。
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = """
        接口动作关联对象类型枚举
        
        统一维护用例关联维护动作的目标对象编码与业务含义，枚举直接持有编码值。
        """)
public enum ActionTargetType implements CodedEnum {

    /**
     * 标签关联对象
     */
    TAG("tag", "标签关联对象"),
    /**
     * 业务链路关联对象
     */
    LINK("link", "业务链路关联对象"),
    /**
     * 数据集关联对象
     */
    DATA_SET("dataSet", "数据集关联对象");

    /**
     * 目标类型编码
     */
    @Schema(description = "目标类型编码")
    private final String code;

    /**
     * 目标类型描述
     */
    @Schema(description = "目标类型描述")
    private final String description;

    /**
     * 根据编码获取枚举
     *
     * @param code 目标类型编码
     * @return 匹配的枚举，未找到则为 null
     */
    public static ActionTargetType fromCode(String code) {
        return CodedEnum.fromCode(ActionTargetType.class, code);
    }

    /**
     * 检查编码是否存在
     *
     * @param code 目标类型编码
     * @return 是否存在
     */
    public static boolean exists(String code) {
        return CodedEnum.exists(ActionTargetType.class, code);
    }
}
