package com.dwl.dao.execution.infrastructure.repository.taskexecution;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.dwl.common.enums.execution.ExecutionTaskStatus;
import com.dwl.dao.execution.mapper.execution.TaskExecutionMapper;
import com.dwl.model.domain.execution.aggregate.TaskExecution;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

import static com.dwl.common.constant.execution.ExecutionConstant.ACCEPTABLE_STATUSES;
import static com.dwl.common.constant.execution.ExecutionConstant.TIMEOUT_RECOVERY_ERROR_MESSAGE;

/**
 * 执行结果受理协作者
 * <p>
 * 超时回收误判后真实终态结果迟到时，只用「状态 error + 超时回收固定文案」做条件更新，
 * 非超时错误与已受理终态不会被覆盖；通过/跳过结果显式写空错误文案，清掉扫描器写入的超时错误。
 * 条件更新成功后按幂等口径补写步骤结果
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TaskExecutionResultAcceptor {

    /**
     * 执行记录 Mapper
     */
    private final TaskExecutionMapper taskExecutionMapper;

    /**
     * 步骤结果写读协作者
     */
    private final ExecutionStepResultWriter stepResultWriter;

    /**
     * 受理正常终态结果
     * <p>
     * 以「执行记录 ID + 可受理状态」做条件更新，命中后才按幂等口径补写步骤结果
     *
     * @param execution 已应用终态的执行记录
     * @return 受理成功返回 true
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean acceptResult(TaskExecution execution) {
        if (Objects.isNull(execution) || Objects.isNull(execution.getId())) {
            return false;
        }
        LambdaUpdateWrapper<TaskExecution> wrapper = new LambdaUpdateWrapper<TaskExecution>()
                .eq(TaskExecution::getId, execution.getId())
                .in(TaskExecution::getStatus, ACCEPTABLE_STATUSES);
        if (taskExecutionMapper.update(execution, wrapper) == 0) {
            return false;
        }
        if (!stepResultWriter.exists(execution.getId())) {
            stepResultWriter.insertNewSteps(execution);
        }
        return true;
    }

    /**
     * 受理迟到的真实终态结果
     *
     * @param execution 已应用终态的执行记录
     * @return 受理成功返回 true
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean acceptLateResult(TaskExecution execution) {
        if (Objects.isNull(execution) || Objects.isNull(execution.getId())) {
            return false;
        }
        LambdaUpdateWrapper<TaskExecution> wrapper = new LambdaUpdateWrapper<TaskExecution>()
                .eq(TaskExecution::getId, execution.getId())
                .eq(TaskExecution::getStatus, ExecutionTaskStatus.ERROR.getCode())
                .eq(TaskExecution::getErrorMessage, TIMEOUT_RECOVERY_ERROR_MESSAGE)
                .set(TaskExecution::getStatus, execution.getStatus())
                .set(TaskExecution::getStartTime, execution.getStartTime())
                .set(TaskExecution::getEndTime, execution.getEndTime())
                .set(TaskExecution::getDurationMs, execution.getDurationMs())
                .set(TaskExecution::getFailedStep, execution.getFailedStep())
                .set(TaskExecution::getErrorMessage, execution.getErrorMessage())
                .set(TaskExecution::getScreenshotUrl, execution.getScreenshotUrl())
                .set(TaskExecution::getVideoUrl, execution.getVideoUrl());
        if (taskExecutionMapper.update(null, wrapper) == 0) {
            return false;
        }
        if (!stepResultWriter.exists(execution.getId())) {
            stepResultWriter.insertNewSteps(execution);
        }
        return true;
    }
}
