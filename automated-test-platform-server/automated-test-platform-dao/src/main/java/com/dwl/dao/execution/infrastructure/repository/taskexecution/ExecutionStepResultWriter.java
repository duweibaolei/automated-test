package com.dwl.dao.execution.infrastructure.repository.taskexecution;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.dao.execution.mapper.execution.ExecutionStepResultMapper;
import com.dwl.model.domain.execution.aggregate.TaskExecution;
import com.dwl.model.domain.execution.entity.ExecutionStepResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 执行步骤结果写读协作者
 * <p>
 * 承接步骤结果的存在性判断与批量补写，供仓储在保存、受理与迟到受理时复用，
 * 避免同一幂等补写逻辑在仓储实现里重复出现
 *
 * @Author ByDWL
 */
@Component
@RequiredArgsConstructor
public class ExecutionStepResultWriter {

    /**
     * 步骤结果 Mapper
     */
    private final ExecutionStepResultMapper executionStepResultMapper;

    /**
     * 判断执行记录是否已写入步骤结果
     *
     * @param executionId 执行记录 ID
     * @return 已存在返回 true
     */
    public boolean exists(Long executionId) {
        if (Objects.isNull(executionId)) {
            return false;
        }
        return executionStepResultMapper.exists(new LambdaQueryWrapper<ExecutionStepResult>()
                .eq(ExecutionStepResult::getExecutionId, executionId));
    }

    /**
     * 写入尚未持久化的步骤结果
     *
     * @param execution 执行记录聚合根
     */
    public void insertNewSteps(TaskExecution execution) {
        List<ExecutionStepResult> results = new ArrayList<>();
        for (ExecutionStepResult stepResult : execution.getStepResults()) {
            if (Objects.isNull(stepResult.getId())) {
                stepResult.setExecutionId(execution.getId());
                results.add(stepResult);
            }
        }
        if (!results.isEmpty()) {
            executionStepResultMapper.insert(results);
        }
    }
}
