package com.dwl.common.enums.testmanagement;

import com.dwl.common.enums.base.CodedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 覆盖范围类型枚举
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = "覆盖范围类型枚举")
public enum ScopeType implements CodedEnum {

    /**
     * 前端页面
     */
    FRONTEND_PAGE("frontend_page", "前端页面"),

    /**
     * 前端组件
     */
    FRONTEND_COMPONENT("frontend_component", "前端组件"),

    /**
     * 后端接口
     */
    BACKEND_API("backend_api", "后端接口"),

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
     * @return ScopeType 枚举，若未找到则为 null
     */
    public static ScopeType fromCode(String code) {
        return CodedEnum.fromCode(ScopeType.class, code);
    }

    /**
     * 检查编码是否存在
     *
     * @param code 编码
     * @return 是否存在
     */
    public static boolean exists(String code) {
        return CodedEnum.exists(ScopeType.class, code);
    }

}
