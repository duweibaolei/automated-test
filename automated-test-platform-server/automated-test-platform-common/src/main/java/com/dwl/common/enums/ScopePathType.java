package com.dwl.common.enums;

import com.dwl.common.enums.base.CodedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 范围路径类型枚举
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = "范围路径类型枚举")
public enum ScopePathType implements CodedEnum {

    /**
     * API 路径
     */
    API_PATH("api_path", "API 路径"),

    /**
     * 文件路径
     */
    FILE_PATH("file_path", "文件路径"),

    /**
     * 类名
     */
    CLASS_NAME("class_name", "类名"),

    /**
     * 方法名
     */
    METHOD_NAME("method_name", "方法名"),

    /**
     * 表名
     */
    TABLE_NAME("table_name", "表名"),

    /**
     * 列名
     */
    COLUMN_NAME("column_name", "列名"),

    /**
     * 组件路径
     */
    COMPONENT_PATH("component_path", "组件路径"),

    /**
     * 路由路径
     */
    ROUTE_PATH("route_path", "路由路径"),

    /**
     * 其他
     */
    OTHER("other", "其他");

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
     * @return ScopePathType 枚举，若未找到则为 null
     */
    public static ScopePathType fromCode(String code) {
        return CodedEnum.fromCode(ScopePathType.class, code);
    }

    /**
     * 检查编码是否存在
     *
     * @param code 编码
     * @return 是否存在
     */
    public static boolean exists(String code) {
        return CodedEnum.exists(ScopePathType.class, code);
    }

    /**
     * 判断是否为 API 相关路径
     *
     * @param code 类型编码
     * @return 是则为 true
     */
    public static boolean isApiRelated(String code) {
        return (API_PATH.code.equals(code) || METHOD_NAME.code.equals(code));
    }

    /**
     * 判断是否为前端相关路径
     *
     * @param code 类型编码
     * @return 是则为 true
     */
    public static boolean isFrontendRelated(String code) {
        return (COMPONENT_PATH.code.equals(code) || ROUTE_PATH.code.equals(code));
    }

    /**
     * 判断是否为数据库相关路径
     *
     * @param code 类型编码
     * @return 是则为 true
     */
    public static boolean isDatabaseRelated(String code) {
        return (TABLE_NAME.code.equals(code) || COLUMN_NAME.code.equals(code));
    }

}
