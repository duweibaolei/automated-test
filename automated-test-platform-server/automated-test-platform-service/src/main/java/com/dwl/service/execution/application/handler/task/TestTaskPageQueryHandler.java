package com.dwl.service.execution.application.handler.task;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.page.PageQueryExecutor;
import com.dwl.common.result.PageResult;
import com.dwl.common.util.StringUtils;
import com.dwl.dao.execution.mapper.task.TestTaskMapper;
import com.dwl.model.domain.execution.aggregate.TestTask;
import com.dwl.service.execution.application.assembler.TestTaskVoAssembler;
import com.dwl.service.execution.application.query.TestTaskPageQuery;
import com.dwl.service.execution.application.vo.task.TestTaskVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 测试任务分页查询处理器
 * <p>
 * CQRS 读操作，直接使用本域 Mapper 组装 VO，不经过领域模型
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        测试任务分页查询处理器
        
        CQRS 读操作，直接使用本域 Mapper 组装 VO，不经过领域模型
        """)
public class TestTaskPageQueryHandler {

    private final TestTaskMapper testTaskMapper;

    /**
     * 处理测试任务分页查询
     *
     * @param query 测试任务分页查询
     * @return 分页结果
     */
    public PageResult<TestTaskVO> handle(TestTaskPageQuery query) {
        String keyword = query.getKeyword();
        LambdaQueryWrapper<TestTask> wrapper = new LambdaQueryWrapper<TestTask>()
                .and(StringUtils.isNotNull(keyword), item -> item
                        .like(TestTask::getTaskNo, keyword)
                        .or()
                        .like(TestTask::getTaskName, keyword))
                .eq(StringUtils.isNotNull(query.getStatus()), TestTask::getStatus, query.getStatus())
                .eq(StringUtils.isNotNull(query.getTriggerSource()),
                        TestTask::getTriggerSource, query.getTriggerSource())
                .orderByDesc(TestTask::getCreatedAt);

        return PageQueryExecutor.execute(testTaskMapper, query, wrapper, TestTaskVoAssembler::toVO);
    }
}
