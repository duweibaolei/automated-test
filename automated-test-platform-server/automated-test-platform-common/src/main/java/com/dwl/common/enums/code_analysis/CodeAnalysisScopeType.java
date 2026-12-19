package com.dwl.common.enums.code_analysis;

import com.dwl.common.enums.base.CodedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 影响范围类型枚举
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = "影响范围类型枚举")
public enum CodeAnalysisScopeType implements CodedEnum {

    /**
     * 前端页面
     */
    FRONTEND_PAGE("frontend_page", "前端页面"),

    /**
     * 前端组件
     */
    FRONTEND_COMPONENT("frontend_component", "前端组件"),

    /**
     * 后端 API
     */
    BACKEND_API("backend_api", "后端 API"),

    /**
     * 后端服务
     */
    BACKEND_SERVICE("backend_service", "后端服务"),

    /**
     * 数据库表
     */
    DATABASE_TABLE("database_table", "数据库表");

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
     * @return CodeAnalysisScopeType 枚举，若未找到则为 null
     */
    public static CodeAnalysisScopeType fromCode(String code) {
        return CodedEnum.fromCode(CodeAnalysisScopeType.class, code);
    }

    /**
     * 检查编码是否存在
     *
     * @param code 编码
     * @return 是否存在
     */
    public static boolean exists(String code) {
        return CodedEnum.exists(CodeAnalysisScopeType.class, code);
    }

    /**
     * 判断是否为前端类型
     *
     * @param code 类型编码
     * @return 是则为 true
     */
    public static boolean isFrontend(String code) {
        return FRONTEND_PAGE.code.equals(code) || FRONTEND_COMPONENT.code.equals(code);
    }

    /**
     * 判断是否为后端类型
     *
     * @param code 类型编码
     * @return 是则为 true
     */
    public static boolean isBackend(String code) {
        return BACKEND_API.code.equals(code) || BACKEND_SERVICE.code.equals(code);
    }

}
