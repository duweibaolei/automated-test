package com.dwl.common.enums;

import com.dwl.common.enums.base.ValuedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Objects;

/**
 * 逻辑删除状态枚举
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = "逻辑删除状态枚举")
public enum DeletedStatus implements ValuedEnum {

    /**
     * 未删除
     */
    NOT_DELETED(0, "未删除"),

    /**
     * 删除
     */
    DELETED(1, "已删除");

    /**
     * 数值
     */
    private final Integer value;

    /**
     * 描述
     */
    private final String description;

    /**
     * 根据数值获取枚举
     *
     * @param value 数值编码
     * @return DeletedStatus 枚举，若未找到则为 null
     */
    public static DeletedStatus of(int value) {
        return ValuedEnum.of(DeletedStatus.class, value);
    }

    /**
     * 检验是否已经删除
     *
     * @param value 数值编码
     * @return 已删除则为 true
     */
    public static boolean isDeleted(int value) {
        return Objects.equals(value, DELETED.value);
    }
}
