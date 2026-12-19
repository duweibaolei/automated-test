package com.dwl.common.page;


import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.query.PageQuery;
import com.dwl.common.result.PageResult;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;
import java.util.Objects;
import java.util.function.Function;

import static com.dwl.common.constant.CommonConstant.UTILITY_CLASS_INSTANTIATION_MESSAGE;

/**
 * 分页查询执行器
 * <p>
 * 统一完成分页参数校验、MyBatis-Plus 分页对象创建、记录转换、批量组装、内存切片和分页结果封装。
 *
 * @Author ByDWL
 */
@Schema(description = """
        分页查询执行器
        
        统一完成分页参数校验、MyBatis-Plus 分页对象创建、记录转换、批量组装、内存切片和分页结果封装。
        """)
public final class PageQueryExecutor {

    private PageQueryExecutor() {
        throw new UnsupportedOperationException(UTILITY_CLASS_INSTANTIATION_MESSAGE);
    }

    /**
     * 执行单表分页查询并转换为 VO 分页结果
     *
     * @param mapper    MyBatis-Plus Mapper
     * @param query     分页查询参数
     * @param wrapper   查询条件
     * @param converter 实体到 VO 的转换函数
     * @param <T>       实体类型
     * @param <V>       VO 类型
     * @return VO 分页结果
     */
    @Schema(description = "执行分页查询并转换结果")
    public static <T, V> PageResult<V> execute(BaseMapper<T> mapper,
                                               PageQuery query,
                                               Wrapper<T> wrapper,
                                               Function<T, V> converter) {
        return execute(query, page -> mapper.selectPage(page, wrapper), converter);
    }

    /**
     * 执行自定义分页查询并逐条转换结果，适用于 Map 行或自定义 SQL
     *
     * @param query     分页查询参数
     * @param pageQuery 分页查询函数
     * @param converter 记录到 VO 的转换函数
     * @param <T>       记录类型
     * @param <V>       VO 类型
     * @return VO 分页结果
     */
    public static <T, V> PageResult<V> execute(PageQuery query,
                                               Function<Page<T>, ? extends IPage<T>> pageQuery,
                                               Function<T, V> converter) {
        return executeBatch(query, pageQuery,
                records -> records.stream().map(converter).toList());
    }

    /**
     * 执行自定义分页查询并批量组装当页结果，适用于需要补齐关联数据的场景
     *
     * @param query     分页查询参数
     * @param pageQuery 分页查询函数
     * @param assembler 当页记录到 VO 列表的组装函数
     * @param <T>       记录类型
     * @param <V>       VO 类型
     * @return VO 分页结果
     */
    public static <T, V> PageResult<V> executeBatch(PageQuery query,
                                                    Function<Page<T>, ? extends IPage<T>> pageQuery,
                                                    Function<List<T>, List<V>> assembler) {
        requireQuery(query);
        Page<T> page = new Page<>(query.getPageNum(), query.getPageSize());
        IPage<T> result = pageQuery.apply(page);
        if (result.getRecords().isEmpty()) {
            return new PageResult<>(List.of(), result.getTotal(), result.getCurrent(), result.getSize());
        }
        List<V> records = assembler.apply(result.getRecords());
        return new PageResult<>(records, result.getTotal(), result.getCurrent(), result.getSize());
    }

    /**
     * 对已加载的完整列表执行统一内存分页，适用于无法下推数据库的读模型
     *
     * @param query 分页查询参数
     * @param list  完整列表
     * @param <T>   记录类型
     * @return 当前页结果
     */
    public static <T> PageResult<T> paginate(PageQuery query, List<T> list) {
        requireQuery(query);
        int pageNum = query.getPageNum();
        int pageSize = query.getPageSize();
        long total = list.size();
        int from = (int) Math.min((long) (pageNum - 1) * pageSize, total);
        int to = (int) Math.min((long) from + pageSize, total);
        return new PageResult<>(list.subList(from, to), total, pageNum, pageSize);
    }

    /**
     * 校验分页查询对象不能为空
     *
     * @param query 分页查询参数
     */
    private static void requireQuery(PageQuery query) {
        if (Objects.isNull(query)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "分页查询参数不能为空");
        }
    }
}
