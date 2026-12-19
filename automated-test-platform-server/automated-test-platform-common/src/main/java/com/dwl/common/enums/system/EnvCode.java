package com.dwl.common.enums.system;

import com.dwl.common.enums.base.CodedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 环境编码枚举
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = "环境编码枚举")
public enum EnvCode implements CodedEnum {

    /**
     * 开发环境
     */
    DEV("dev", "开发环境"),

    /**
     * 集成测试环境
     */
    SIT("sit", "集成测试环境"),

    /**
     * 用户验收测试环境
     */
    UAT("uat", "用户验收测试环境"),

    /**
     * 生产环境
     */
    PROD("prod", "生产环境"),

    /**
     * 自定义环境
     */
    CUSTOM("custom", "自定义环境");

    /**
     * 环境编码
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
     * @return EnvCode 枚举，若未找到则为 null
     */
    public static EnvCode fromCode(String code) {
        return CodedEnum.fromCode(EnvCode.class, code);
    }

    /**
     * 检查编码是否存在
     *
     * @param code 编码
     * @return 是否存在
     */
    public static boolean exists(String code) {
        return CodedEnum.exists(EnvCode.class, code);
    }

}
