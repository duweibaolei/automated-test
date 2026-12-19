package com.dwl.common.constant.common;

import io.swagger.v3.oas.annotations.media.Schema;

import static com.dwl.common.constant.CommonConstant.CONSTANT_CLASS_INSTANTIATION_MESSAGE;

/**
 * 分页参数常量
 * <p>
 * 统一维护页码和页面大小的默认值及上限。
 *
 * @Author ByDWL
 */
@Schema(description = """
        分页参数常量
        
        统一维护页码和页面大小的默认值及上限。
        """)
public final class PageConstant {

    /**
     * 最小页码
     */
    public static final int MIN_PAGE_NUM = 1;
    /**
     * 最小每页条数
     */
    public static final int MIN_PAGE_SIZE = 1;
    /**
     * 默认页码（从 1 开始）
     */
    public static final int DEFAULT_PAGE_NUM = MIN_PAGE_NUM;
    /**
     * 默认页码字符串，用于请求参数注解
     */
    public static final String DEFAULT_PAGE_NUM_VALUE = "" + DEFAULT_PAGE_NUM;
    /**
     * 默认页面大小
     */
    public static final int DEFAULT_PAGE_SIZE = 10;
    /**
     * 默认页面大小字符串，用于请求参数注解
     */
    public static final String DEFAULT_PAGE_SIZE_VALUE = "" + DEFAULT_PAGE_SIZE;
    /**
     * 最大页面大小
     */
    public static final int MAX_PAGE_SIZE = 100;

    private PageConstant() {
        throw new UnsupportedOperationException(CONSTANT_CLASS_INSTANTIATION_MESSAGE);
    }
}
