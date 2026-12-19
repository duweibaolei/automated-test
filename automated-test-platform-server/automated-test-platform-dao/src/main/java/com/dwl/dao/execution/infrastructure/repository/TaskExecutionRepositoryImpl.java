package com.dwl.dao.execution.infrastructure.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.dwl.common.enums.execution.ExecutionTaskStatus;
import com.dwl.dao.execution.infrastructure.repository.taskexecution.ExecutionStepResultWriter;
import com.dwl.dao.execution.infrastructure.repository.taskexecution.TaskExecutionResultAcceptor;
import com.dwl.dao.execution.mapper.execution.TaskExecutionMapper;
import com.dwl.model.domain.execution.aggregate.TaskExecution;
import com.dwl.model.domain.execution.repository.TaskExecutionRepository;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

import static com.dwl.common.constant.execution.ExecutionConstant.ACCEPTABLE_STATUSES;

/**
 * 任务执行记录仓储实现
 * <p>
 * 基础设施层，实现领域层的 TaskExecutionRepository 接口，
 * 状态回写以「执行记录 ID + 非终态」条件更新保证幂等，步骤结果随聚合根同步写入。
 *
 * @Author ByDWL
 */
@Schema(description = """
        任务执行记录仓储实现
        
        基础设施层，实现领域层的 TaskExecutionRepository 接口，
        状态回写以「执行记录 ID + 非终态」条件更新保证幂等，步骤结果随聚合根同步写入。
        """)
@Slf4j
@Repository
@RequiredArgsConstructor
public class TaskExecutionRepositoryImpl implements TaskExecutionRepository {

    private final TaskExecutionMapper taskExecutionMapper;
    private final ExecutionStepResultWriter stepResultWriter;
    private final TaskExecutionResultAcceptor resultAcceptor;

    /**
     * 根据 ID 查找执行记录
     *
     * @param id 执行记录 ID
     * @return 执行记录聚合根，未找到返回 null
     */
    @Override
    public TaskExecution findById(Long id) {
        return taskExecutionMapper.selectById(id);
    }

    /**
     * 保存执行记录（新增或更新，含新增的步骤结果）
     *
     * @param execution 执行记录聚合根
     * @return 保存后的执行记录
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public TaskExecution save(TaskExecution execution) {
        taskExecutionMapper.insertOrUpdate(execution);
        insertNewSteps(execution);
        return execution;
    }

    /**
     * 根据 ID 删除执行记录（逻辑删除）
     *
     * @param id 执行记录 ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteById(Long id) {
        taskExecutionMapper.deleteById(id);
    }

    /**
     * 判断执行记录是否存在
     *
     * @param id 执行记录 ID
     * @return 存在返回 true
     */
    @Override
    public boolean existsById(Long id) {
        return taskExecutionMapper.exists(new LambdaQueryWrapper<TaskExecution>()
                .eq(TaskExecution::getId, id));
    }

    /**
     * 查询任务下的全部执行记录
     *
     * @param taskId 任务 ID
     * @return 执行记录列表
     */
    @Override
    public List<TaskExecution> findByTaskId(Long taskId) {
        return taskExecutionMapper.selectList(new LambdaQueryWrapper<TaskExecution>()
                .eq(TaskExecution::getTaskId, taskId)
                .orderByAsc(TaskExecution::getId));
    }

    /**
     * 查询任务指定执行次数下的执行记录
     *
     * @param taskId    任务 ID
     * @param attemptNo 执行次数
     * @return 执行记录列表
     */
    @Override
    public List<TaskExecution> findByTaskIdAndAttemptNo(Long taskId, Integer attemptNo) {
        return taskExecutionMapper.selectList(new LambdaQueryWrapper<TaskExecution>()
                .eq(TaskExecution::getTaskId, taskId)
                .eq(TaskExecution::getAttemptNo, attemptNo)
                .orderByAsc(TaskExecution::getId));
    }

    /**
     * 批量保存执行记录（新增）
     *
     * @param executions 执行记录列表
     * @return 回填 ID 后的执行记录列表
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<TaskExecution> saveAll(List<TaskExecution> executions) {
        if (Objects.isNull(executions) || executions.isEmpty()) {
            return List.of();
        }
        executions.forEach(taskExecutionMapper::insert);
        return executions;
    }

    /**
     * 受理节点回传的执行结果
     *
     * @param execution 已完成状态迁移的执行记录
     * @return 受理成功返回 true
     */
    @Override
    public boolean acceptResult(TaskExecution execution) {
        return resultAcceptor.acceptResult(execution);
    }

    /**
     * 受理迟到的真实终态结果
     * <p>
     * 条件更新、字段映射与步骤结果补写由 {@link LateResultAcceptor} 承载，
     * 只用「状态 error + 超时回收固定文案」做条件更新，非超时错误不会被覆盖
     *
     * @param execution 已应用终态的执行记录
     * @return 受理成功返回 true
     */
    @Override
    public boolean acceptLateResult(TaskExecution execution) {
        return resultAcceptor.acceptLateResult(execution);
    }

    /**
     * 条件取消仍处于非终态的执行记录
     *
     * @param execution 已置为 cancelled 的执行记录
     * @return 取消成功返回 true
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean cancelIfActive(TaskExecution execution) {
        if (Objects.isNull(execution) || Objects.isNull(execution.getId())) {
            return false;
        }
        LambdaUpdateWrapper<TaskExecution> wrapper = new LambdaUpdateWrapper<TaskExecution>()
                .eq(TaskExecution::getId, execution.getId())
                .in(TaskExecution::getStatus, ACCEPTABLE_STATUSES)
                .set(TaskExecution::getStatus, ExecutionTaskStatus.CANCELLED.getCode())
                .set(TaskExecution::getEndTime, execution.getEndTime())
                .set(TaskExecution::getDurationMs, execution.getDurationMs());
        return taskExecutionMapper.update(null, wrapper) > 0;
    }

    /**
     * 判断执行记录是否已有步骤结果
     *
     * @param executionId 执行记录 ID
     * @return 已存在返回 true
     */
    @Override
    public boolean existsStepResult(Long executionId) {
        return stepResultWriter.exists(executionId);
    }

    /**
     * 查询存在超时 pending 执行记录的任务 ID
     *
     * @param threshold 创建时间阈值
     * @param limit     最多返回任务数
     * @return 任务 ID 列表
     */
    @Override
    public List<Long> findRedispatchTaskIds(LocalDateTime threshold, int limit) {
        if (Objects.isNull(threshold) || limit <= 0) {
            return List.of();
        }
        return taskExecutionMapper.selectRedispatchTaskIds(threshold, limit);
    }

    /**
     * 查询执行超时的 running 执行记录
     *
     * @param threshold 超时阈值
     * @param limit     最多返回记录数
     * @return 超时执行记录列表
     */
    @Override
    public List<TaskExecution> findTimeoutRunningExecutions(LocalDateTime threshold, int limit) {
        if (Objects.isNull(threshold) || limit <= 0) {
            return List.of();
        }
        return taskExecutionMapper.selectTimeoutRunningExecutions(threshold, limit);
    }

    /**
     * 条件回收超时的执行记录
     *
     * @param executionId  执行记录 ID
     * @param threshold    超时阈值
     * @param now          回收时间
     * @param errorMessage 回收原因
     * @return 回收成功返回 true
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean recoverTimeoutExecution(Long executionId, LocalDateTime threshold,
                                           LocalDateTime now, String errorMessage) {
        if (Objects.isNull(executionId) || Objects.isNull(threshold) || Objects.isNull(now)) {
            return false;
        }
        return taskExecutionMapper.recoverTimeoutExecution(executionId, threshold, now, errorMessage) > 0;
    }

    /**
     * 原子认领执行记录用于派发
     *
     * @param execution 已置为 running 的执行记录
     * @return 认领成功返回 true
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean claimForDispatch(TaskExecution execution) {
        if (Objects.isNull(execution) || Objects.isNull(execution.getId())) {
            return false;
        }
        LambdaUpdateWrapper<TaskExecution> wrapper = new LambdaUpdateWrapper<TaskExecution>()
                .eq(TaskExecution::getId, execution.getId())
                .eq(TaskExecution::getStatus, ExecutionTaskStatus.PENDING.getCode());
        TaskExecution update = new TaskExecution();
        update.setStatus(ExecutionTaskStatus.RUNNING.getCode());
        update.setNodeId(execution.getNodeId());
        update.setStartTime(execution.getStartTime());
        return taskExecutionMapper.update(update, wrapper) > 0;
    }

    /**
     * 统计各节点正在执行的任务数
     *
     * @param nodeIds 节点 ID 列表
     * @return 节点 ID 到正在执行数的映射
     */
    @Override
    public Map<Long, Integer> countRunningByNodeIds(Collection<Long> nodeIds) {
        if (Objects.isNull(nodeIds) || nodeIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, Integer> counts = new HashMap<>();
        for (Map<String, Object> row : taskExecutionMapper.selectRunningCountByNodeIds(nodeIds)) {
            Object nodeId = row.get("nodeId");
            Object count = row.get("cnt");
            if (Objects.isNull(nodeId) || Objects.isNull(count)) {
                continue;
            }
            counts.put(Long.valueOf(String.valueOf(nodeId)), Integer.parseInt(String.valueOf(count)));
        }
        return counts;
    }

    /**
     * 写入尚未持久化的步骤结果
     * <p>
     * 幂等补写由 {@link ExecutionStepResultWriter} 承载，供保存、受理与迟到受理共用
     *
     * @param execution 执行记录聚合根
     */
    private void insertNewSteps(TaskExecution execution) {
        stepResultWriter.insertNewSteps(execution);
    }
}
