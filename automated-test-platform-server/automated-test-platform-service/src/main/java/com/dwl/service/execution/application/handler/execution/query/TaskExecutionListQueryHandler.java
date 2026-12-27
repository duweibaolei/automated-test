package com.dwl.service.execution.application.handler.execution.query;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.dao.execution.mapper.execution.TaskExecutionMapper;
import com.dwl.dao.execution.mapper.task.TestTaskMapper;
import com.dwl.model.domain.execution.aggregate.TaskExecution;
import com.dwl.model.domain.execution.port.testcase.TestCaseInfo;
import com.dwl.model.domain.execution.port.testcase.TestCaseInfoPort;
import com.dwl.service.execution.application.assembler.ExecutionVoAssembler;
import com.dwl.service.execution.application.query.task.TaskExecutionListQuery;
import com.dwl.service.execution.application.vo.execution.TaskExecutionVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 任务执行记录列表查询处理器
 * <p>
 * CQRS 读操作，执行记录与用例展示信息分别读取；用例信息经执行域 Port 获取
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TaskExecutionListQueryHandler {

    /** 协作依赖：{@link TestTaskMapper} */
    private final TestTaskMapper testTaskMapper;
    /** 协作依赖：{@link TaskExecutionMapper} */
    private final TaskExecutionMapper taskExecutionMapper;
    /** 协作依赖：{@link TestCaseInfoPort} */
    private final TestCaseInfoPort testCaseInfoPort;

    /**
     * 处理任务执行记录列表查询
     *
     * @param query 任务执行记录列表查询
     * @return 执行记录列表
     */
    public List<TaskExecutionVO> handle(TaskExecutionListQuery query) {
        if (Objects.isNull(testTaskMapper.selectById(query.getTaskId()))) {
            throw new BusinessException(ErrorCode.TASK_NOT_FOUND);
        }
        List<TaskExecution> executions = taskExecutionMapper.selectList(
                new LambdaQueryWrapper<TaskExecution>()
                        .eq(TaskExecution::getTaskId, query.getTaskId())
                        .orderByAsc(TaskExecution::getId));
        List<Long> caseIds = executions.stream().map(TaskExecution::getCaseId).distinct().toList();
        Map<Long, TestCaseInfo> caseInfoMap = testCaseInfoPort.findByIds(caseIds).stream()
                .collect(Collectors.toMap(TestCaseInfo::id, Function.identity(),
                        (existing, ignored) -> existing));
        return executions.stream()
                .map(execution -> ExecutionVoAssembler.toVO(execution,
                        caseInfoMap.get(execution.getCaseId())))
                .toList();
    }
}
