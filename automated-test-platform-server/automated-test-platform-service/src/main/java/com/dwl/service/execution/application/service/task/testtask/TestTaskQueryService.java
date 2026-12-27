package com.dwl.service.execution.application.service.task.testtask;

import com.dwl.common.ddd.ApplicationService;
import com.dwl.common.result.PageResult;
import com.dwl.service.execution.application.handler.task.query.TaskOverviewQueryHandler;
import com.dwl.service.execution.application.handler.task.query.TestTaskDetailQueryHandler;
import com.dwl.service.execution.application.handler.task.query.TestTaskPageQueryHandler;
import com.dwl.service.execution.application.query.task.TestTaskDetailQuery;
import com.dwl.service.execution.application.query.task.TestTaskPageQuery;
import com.dwl.service.execution.application.vo.task.TaskOverviewVO;
import com.dwl.service.execution.application.vo.task.TestTaskDetailVO;
import com.dwl.service.execution.application.vo.task.TestTaskVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 测试任务查询应用服务
 * <p>
 * 执行管控域任务分页、详情与全局概览的读操作入口，负责 QueryHandler 编排，不包含业务规则；
 * 写操作分别由 {@link TestTaskCommandService}、{@link TestTaskLifecycleService} 承担
 *
 * @Author ByDWL
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Schema(description = """
        测试任务查询应用服务
        
        执行管控域任务分页、详情与全局概览的读操作入口，负责 QueryHandler 编排，不包含业务规则；
        写操作分别由 TestTaskCommandService、TestTaskLifecycleService 承担
        """)
public class TestTaskQueryService implements ApplicationService {

    /** 协作依赖：{@link TestTaskPageQueryHandler} */
    private final TestTaskPageQueryHandler testTaskPageQueryHandler;
    /** 协作依赖：{@link TestTaskDetailQueryHandler} */
    private final TestTaskDetailQueryHandler testTaskDetailQueryHandler;
    /** 协作依赖：{@link TaskOverviewQueryHandler} */
    private final TaskOverviewQueryHandler taskOverviewQueryHandler;

    /**
     * 分页查询测试任务
     *
     * @param query 测试任务分页查询
     * @return 分页结果
     */
    public PageResult<TestTaskVO> page(TestTaskPageQuery query) {
        log.info("分页查询测试任务：keyword={}，status={}，triggerSource={}",
                query.getKeyword(), query.getStatus(), query.getTriggerSource());
        return testTaskPageQueryHandler.handle(query);
    }

    /**
     * 查询测试任务详情
     *
     * @param query 测试任务详情查询
     * @return 任务详情
     */
    public TestTaskDetailVO getDetail(TestTaskDetailQuery query) {
        log.info("查询测试任务详情：taskId={}", query.getTaskId());
        return testTaskDetailQueryHandler.handle(query);
    }

    /**
     * 查询任务全局概览
     *
     * @return 按状态统计的任务概览
     */
    public TaskOverviewVO overview() {
        return taskOverviewQueryHandler.handle();
    }
}
