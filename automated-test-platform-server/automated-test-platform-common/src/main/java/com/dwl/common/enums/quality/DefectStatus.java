package com.dwl.common.enums.quality;

import com.dwl.common.enums.base.CodedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 缺陷状态枚举
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = "缺陷状态枚举")
public enum DefectStatus implements CodedEnum {

    /**
     * 已打开
     */
    OPEN("open", "已打开"),

    /**
     * 已解决
     */
    RESOLVED("resolved", "已解决"),

    /**
     * 已关闭
     */
    CLOSED("closed", "已关闭"),

    /**
     * 重新打开
     */
    REOPENED("reopened", "重新打开"),

    /**
     * 延期处理
     */
    DEFERRED("deferred", "延期处理"),

    /**
     * 不予处理
     */
    WONT_FIX("wont_fix", "不予处理");

    /**
     * 状态编码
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
     * @return DefectStatus 枚举，若未找到则为 null
     */
    public static DefectStatus fromCode(String code) {
        return CodedEnum.fromCode(DefectStatus.class, code);
    }

    /**
     * 检查编码是否存在
     *
     * @param code 编码
     * @return 是否存在
     */
    public static boolean exists(String code) {
        return CodedEnum.exists(DefectStatus.class, code);
    }

    /**
     * 判断是否为活跃状态
     *
     * @param code 状态编码
     * @return 已打开或重新打开则为 true
     */
    public static boolean isActive(String code) {
        return OPEN.code.equals(code) || REOPENED.code.equals(code);
    }

    /**
     * 判断是否为已结束状态
     *
     * @param code 状态编码
     * @return 已关闭、延期或不予处理则为 true
     */
    public static boolean isEnded(String code) {
        return CLOSED.code.equals(code) || DEFERRED.code.equals(code) || WONT_FIX.code.equals(code);
    }

}
