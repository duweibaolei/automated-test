package com.dwl.common.result;


import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 分页结果包装类
 * <p>
 * 封装分页查询的结果数据（数据列表和分页元数据）
 *
 * @Author ByDWL
 */
@Data
@NoArgsConstructor
@Schema(description = """
        分页结果包装类
        
        封装分页查询的结果数据（数据列表和分页元数据）
        """)
public class PageResult<T> implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;


    /**
     * 通用数据类型
     */
    @Schema(description = "通用数据类型")
    private List<T> data;

    /**
     * 总记录数
     */
    @Schema(description = "总记录数",
            example = "100")
    private long total;

    /**
     * 当前页码（从 1 开始）
     */
    @Schema(description = "当前页码（从 1 开始）",
            example = "1")
    private long pageNum;

    /**
     * 页面大小
     */
    @Schema(description = "页面大小",
            example = "10")
    private long pageSize;

    /**
     * 总页数
     */
    @Schema(description = "总页数",
            example = "10")
    private long pages;

    /**
     * 根据分页参数构造分页结果
     *
     * @param data     通用数据类型
     * @param total    总记录数
     * @param pageNum  当前页码
     * @param pageSize 页面大小
     */
    public PageResult(List<T> data, long total, long pageNum, long pageSize) {
        this.data = data;
        this.total = total;
        this.pageNum = pageNum;
        this.pageSize = pageSize;
        this.pages = pageSize > 0 ? (total + pageSize - 1) / pageSize : 0;
    }

}

