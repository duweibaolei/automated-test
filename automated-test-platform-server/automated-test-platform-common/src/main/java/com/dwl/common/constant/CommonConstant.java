package com.dwl.common.constant;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 通用基础常量
 * <p>
 * 统一维护跨领域共享的提示文案、内容类型与公共接口路径。
 *
 * @Author ByDWL
 */
@Schema(description = """
        通用基础常量
        
        统一维护跨领域共享的提示文案、内容类型与公共接口路径。
        """)
public final class CommonConstant {

    /**
     * 工具类禁止实例化提示
     */
    public static final String UTILITY_CLASS_INSTANTIATION_MESSAGE = "工具类不允许实例化";
    /**
     * 常量类禁止实例化提示
     */
    public static final String CONSTANT_CLASS_INSTANTIATION_MESSAGE = "常量类不允许实例化";
    /**
     * CSV 导出内容类型
     */
    public static final String CSV_CONTENT_TYPE = "text/csv;charset=UTF-8";
    /**
     * JSON 导入导出内容类型
     */
    public static final String JSON_CONTENT_TYPE = "application/json;charset=UTF-8";
    /**
     * 空 JSON 数组文本
     */
    public static final String EMPTY_JSON_ARRAY = "[]";
    /**
     * 健康检查接口路径
     */
    public static final String HEALTH_PATH = "/api/health";
    /**
     * 健康检查正常状态
     */
    public static final String HEALTH_STATUS_UP = "UP";

    private CommonConstant() {
        throw new UnsupportedOperationException(CONSTANT_CLASS_INSTANTIATION_MESSAGE);
    }
}
