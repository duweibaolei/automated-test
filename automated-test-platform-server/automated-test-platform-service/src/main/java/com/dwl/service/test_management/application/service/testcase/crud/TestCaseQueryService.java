package com.dwl.service.test_management.application.service.testcase.crud;

import com.dwl.common.ddd.ApplicationService;
import com.dwl.common.result.PageResult;
import com.dwl.service.test_management.application.handler.testcase.query.TestCaseDetailQueryHandler;
import com.dwl.service.test_management.application.handler.testcase.query.TestCasePageQueryHandler;
import com.dwl.service.test_management.application.query.TestCaseDetailQuery;
import com.dwl.service.test_management.application.query.TestCasePageQuery;
import com.dwl.service.test_management.application.vo.testcase.TestCaseDetailVO;
import com.dwl.service.test_management.application.vo.testcase.TestCaseVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 测试用例基础查询应用服务
 * <p>
 * 只编排用例分页与详情查询，读操作走 QueryHandler。
 *
 * @Author ByDWL
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Schema(description = """
        测试用例基础查询应用服务
        
        只编排用例分页与详情查询，读操作走 QueryHandler。
        """)
public class TestCaseQueryService implements ApplicationService {

    /** 协作依赖：{@link TestCasePageQueryHandler} */
    private final TestCasePageQueryHandler testCasePageQueryHandler;
    /** 协作依赖：{@link TestCaseDetailQueryHandler} */
    private final TestCaseDetailQueryHandler testCaseDetailQueryHandler;

    /**
     * 分页查询测试用例
     *
     * @param query 测试用例分页查询
     * @return 分页结果
     */
    public PageResult<TestCaseVO> page(TestCasePageQuery query) {
        log.info("分页查询测试用例：keyword={}，status={}，pageNum={}，pageSize={}",
                query.getKeyword(), query.getStatus(), query.getPageNum(), query.getPageSize());
        return testCasePageQueryHandler.handle(query);
    }

    /**
     * 查询测试用例详情
     *
     * @param query 测试用例详情查询
     * @return 用例详情
     */
    public TestCaseDetailVO getDetail(TestCaseDetailQuery query) {
        log.info("查询测试用例详情：caseId={}", query.getCaseId());
        return testCaseDetailQueryHandler.handle(query);
    }
}
