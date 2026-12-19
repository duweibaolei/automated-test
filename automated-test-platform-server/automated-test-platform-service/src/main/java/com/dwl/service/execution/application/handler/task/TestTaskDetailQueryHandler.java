package com.dwl.service.execution.application.handler.task;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.dao.execution.mapper.task.TaskCaseRelationMapper;
import com.dwl.dao.execution.mapper.task.TestTaskMapper;
import com.dwl.model.domain.execution.aggregate.TestTask;
import com.dwl.model.domain.execution.entity.TaskCaseRelation;
import com.dwl.model.domain.execution.port.testcase.TestCaseInfo;
import com.dwl.model.domain.execution.port.testcase.TestCaseInfoPort;
import com.dwl.service.execution.application.assembler.TestTaskVoAssembler;
import com.dwl.service.execution.application.query.TestTaskDetailQuery;
import com.dwl.service.execution.application.vo.task.TaskCaseVO;
import com.dwl.service.execution.application.vo.task.TestTaskDetailVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 测试任务详情查询处理器
 * <p>
 * CQRS 读操作，任务与用例关联分别读取；用例展示信息经执行域 Port 获取，不直接读测试管理域 Mapper
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        测试任务详情查询处理器
        
        CQRS 读操作，任务与用例关联分别读取；用例展示信息经执行域 Port 获取，不直接读测试管理域 Mapper
        """)
public class TestTaskDetailQueryHandler {

    private final TestTaskMapper testTaskMapper;
    private final TaskCaseRelationMapper taskCaseRelationMapper;
    private final TestCaseInfoPort testCaseInfoPort;

    /**
     * 处理测试任务详情查询
     *
     * @param query 测试任务详情查询
     * @return 任务详情
     */
    public TestTaskDetailVO handle(TestTaskDetailQuery query) {
        TestTask testTask = testTaskMapper.selectById(query.getTaskId());
        if (Objects.isNull(testTask)) {
            throw new BusinessException(ErrorCode.TASK_NOT_FOUND);
        }

        List<TaskCaseRelation> relations = taskCaseRelationMapper.selectList(
                new LambdaQueryWrapper<TaskCaseRelation>()
                        .eq(TaskCaseRelation::getTaskId, testTask.getId())
                        .orderByAsc(TaskCaseRelation::getId));
        List<Long> caseIds = relations.stream().map(TaskCaseRelation::getCaseId).toList();
        Map<Long, TestCaseInfo> caseInfoMap = TestTaskVoAssembler.toCaseInfoMap(
                testCaseInfoPort.findByIds(caseIds));

        List<TaskCaseVO> cases = relations.stream()
                .map(relation -> TestTaskVoAssembler.toCaseVO(
                        relation.getCaseId(), caseInfoMap.get(relation.getCaseId())))
                .collect(Collectors.toList());
        return TestTaskVoAssembler.toDetailVO(testTask, cases);
    }
}
