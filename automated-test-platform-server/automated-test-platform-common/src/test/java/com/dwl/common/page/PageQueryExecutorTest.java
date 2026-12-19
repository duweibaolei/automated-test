package com.dwl.common.page;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dwl.common.constant.common.PageConstant;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.query.PageQuery;
import com.dwl.common.result.PageResult;
import io.swagger.v3.oas.annotations.media.Schema;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 分页查询执行器测试
 *
 * @Author ByDWL
 */
@Schema(description = "分页查询执行器测试")
class PageQueryExecutorTest {

    /**
     * 验证非法分页参数统一回退，超过上限的页大小被截断
     */
    @Test
    void shouldNormalizePageParameters() {
        TestPageQuery query = new TestPageQuery(0, PageConstant.MAX_PAGE_SIZE + 1);

        assertThat(query.getPageNum()).isEqualTo(PageConstant.DEFAULT_PAGE_NUM);
        assertThat(query.getPageSize()).isEqualTo(PageConstant.MAX_PAGE_SIZE);

        TestPageQuery invalidSizeQuery = new TestPageQuery(2, 0);
        assertThat(invalidSizeQuery.getPageSize()).isEqualTo(PageConstant.DEFAULT_PAGE_SIZE);
    }

    /**
     * 验证自定义分页查询使用规范化参数，并保留数据库返回的分页元数据
     */
    @Test
    void shouldExecuteQueryAndConvertRecords() {
        TestPageQuery query = new TestPageQuery(0, 2);

        PageResult<String> result = PageQueryExecutor.<Integer, String>execute(query, (Page<Integer> page) -> {
            assertThat(page.getCurrent()).isEqualTo(1);
            assertThat(page.getSize()).isEqualTo(2);
            Page<Integer> resultPage = new Page<>(page.getCurrent(), page.getSize(), 5);
            resultPage.setRecords(List.of(1, 2));
            return resultPage;
        }, String::valueOf);

        assertThat(result.getData()).containsExactly("1", "2");
        assertThat(result.getTotal()).isEqualTo(5);
        assertThat(result.getPageNum()).isEqualTo(1);
        assertThat(result.getPageSize()).isEqualTo(2);
        assertThat(result.getPages()).isEqualTo(3);
    }

    /**
     * 验证空页不执行批量关联组装
     */
    @Test
    void shouldSkipAssemblerWhenPageEmpty() {
        AtomicBoolean assembled = new AtomicBoolean(false);
        TestPageQuery query = new TestPageQuery(1, 10);

        PageResult<String> result = PageQueryExecutor.<Integer, String>executeBatch(query, (Page<Integer> page) -> {
            Page<Integer> resultPage = new Page<>(1, 10, 0);
            resultPage.setRecords(List.of());
            return resultPage;
        }, records -> {
            assembled.set(true);
            return List.of();
        });

        assertThat(result.getData()).isEmpty();
        assertThat(result.getTotal()).isZero();
        assertThat(assembled).isFalse();
    }

    /**
     * 验证批量组装回调接收当前页记录，并保留分页结果
     */
    @Test
    void shouldAssembleRecordsInBatch() {
        TestPageQuery query = new TestPageQuery(1, 2);

        PageResult<String> result = PageQueryExecutor.<Integer, String>executeBatch(query, page -> {
            Page<Integer> resultPage = new Page<>(1, 2, 3);
            resultPage.setRecords(List.of(1, 2));
            return resultPage;
        }, records -> records.stream().map(record -> "编号-" + record).toList());

        assertThat(result.getData()).containsExactly("编号-1", "编号-2");
        assertThat(result.getTotal()).isEqualTo(3);
        assertThat(result.getPages()).isEqualTo(2);
    }

    /**
     * 验证内存分页返回当前页，页码超出范围时返回空列表且总数不变
     */
    @Test
    void shouldPaginateFullListInMemory() {
        List<Integer> source = List.of(1, 2, 3, 4, 5);

        PageResult<Integer> secondPage = PageQueryExecutor.paginate(
                new TestPageQuery(2, 2), source);
        PageResult<Integer> outOfRangePage = PageQueryExecutor.paginate(
                new TestPageQuery(10, 2), source);

        assertThat(secondPage.getData()).containsExactly(3, 4);
        assertThat(secondPage.getTotal()).isEqualTo(5);
        assertThat(secondPage.getPages()).isEqualTo(3);
        assertThat(outOfRangePage.getData()).isEmpty();
        assertThat(outOfRangePage.getTotal()).isEqualTo(5);
    }

    /**
     * 验证空查询对象统一抛出业务异常
     */
    @Test
    void shouldRejectNullQuery() {
        assertThatThrownBy(() -> PageQueryExecutor.paginate(null, List.of()))
                .isInstanceOf(BusinessException.class)
                .hasMessage("分页查询参数不能为空");
    }

    /**
     * 测试用分页查询
     */
    private static final class TestPageQuery extends PageQuery {

        /**
         * 构造分页查询
         *
         * @param pageNum  页码
         * @param pageSize 每页条数
         */
        private TestPageQuery(int pageNum, int pageSize) {
            setPageNum(pageNum);
            setPageSize(pageSize);
        }
    }
}
