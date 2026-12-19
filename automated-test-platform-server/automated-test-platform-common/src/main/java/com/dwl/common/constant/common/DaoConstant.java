package com.dwl.common.constant.common;

import io.swagger.v3.oas.annotations.media.Schema;

import static com.dwl.common.constant.CommonConstant.CONSTANT_CLASS_INSTANTIATION_MESSAGE;

/**
 * 数据访问常量
 * <p>
 * 统一维护持久化字段名与 QueryWrapper 拼接使用的 SQL 片段。
 *
 * @Author ByDWL
 */
@Schema(description = """
        数据访问常量
        
        统一维护 QueryWrapper 拼接使用的 SQL 片段。
        """)
public final class DaoConstant {

    /**
     * 只取一条记录的 SQL 片段
     */
    public static final String LIMIT_ONE = "LIMIT 1";
    /**
     * 主键字段名
     */
    public static final String FIELD_ID = "id";
    /**
     * 创建时间字段名
     */
    public static final String FIELD_CREATED_AT = "createdAt";
    /**
     * 更新时间字段名
     */
    public static final String FIELD_UPDATED_AT = "updatedAt";
    /**
     * 逻辑删除标记字段名
     */
    public static final String FIELD_IS_DELETE = "isDelete";

    private DaoConstant() {
        throw new UnsupportedOperationException(CONSTANT_CLASS_INSTANTIATION_MESSAGE);
    }
}
