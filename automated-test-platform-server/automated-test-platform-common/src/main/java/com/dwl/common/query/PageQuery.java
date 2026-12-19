package com.dwl.common.query;


import com.dwl.common.constant.common.PageConstant;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.io.Serial;
import java.io.Serializable;

/**
 * 分页查询基类
 * <p>
 * 统一维护页码和每页条数，非法值在读取时自动回退到默认值。
 *
 * @Author ByDWL
 */
@Data
@SuperBuilder
@NoArgsConstructor
@Schema(description = """
        分页查询基类
        
        统一维护页码和每页条数，非法值在读取时自动回退到默认值。
        """)
public abstract class PageQuery implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 页码，从 1 开始
     */
    @Schema(description = "页码，从 1 开始",
            example = "1")
    @Builder.Default
    private int pageNum = PageConstant.DEFAULT_PAGE_NUM;

    /**
     * 每页条数，最大 100
     */
    @Schema(description = "每页条数，最大 100",
            example = "10")
    @Builder.Default
    private int pageSize = PageConstant.DEFAULT_PAGE_SIZE;

    /**
     * 获取规范化后的页码
     *
     * @return 页码小于 1 时返回默认页码
     */
    public int getPageNum() {
        return pageNum < PageConstant.MIN_PAGE_NUM ? PageConstant.DEFAULT_PAGE_NUM : pageNum;
    }

    /**
     * 获取规范化后的每页条数
     * <p>
     * 小于最小值时回退到默认值，超过最大值时截断到最大值。
     *
     * @return 规范化后的每页条数
     */
    public int getPageSize() {
        int normalizedSize = pageSize < PageConstant.MIN_PAGE_SIZE
                ? PageConstant.DEFAULT_PAGE_SIZE : pageSize;
        return Math.min(normalizedSize, PageConstant.MAX_PAGE_SIZE);
    }
}
