package com.dwl.common.enums.execution;

import com.dwl.common.enums.base.CodedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 定位策略枚举
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = "定位策略枚举")
public enum LocatorStrategy implements CodedEnum {

    /**
     * 优先主定位器
     */
    PRIMARY_BACKUP("primary-backup", "优先主定位器"),
    /**
     * 优先备用定位器
     */
    BACKUP_PRIMARY("backup-primary", "优先备用定位器"),
    /**
     * 仅主定位器
     */
    PRIMARY_ONLY("primary-only", "仅主定位器"),
    /**
     * 仅备用定位器
     */
    BACKUP_ONLY("backup-only", "仅备用定位器"),
    /**
     * 智能选择
     */
    SMART("smart", "智能选择");
    /**
     * 策略编码
     */
    private final String code;

    /**
     * 中文描述
     */
    private final String description;


    /**
     * 根据编码获取枚举
     *
     * @param code 编码
     * @return LocatorStrategy 枚举，若未找到则为 null
     */
    public static LocatorStrategy fromCode(String code) {
        return CodedEnum.fromCode(LocatorStrategy.class, code);
    }

    /**
     * 检查编码是否存在
     *
     * @param code 编码
     * @return 是否存在
     */
    public static boolean exists(String code) {
        return CodedEnum.exists(LocatorStrategy.class, code);
    }

}
