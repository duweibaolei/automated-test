package com.dwl.service.execution.application.handler.task;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.enums.execution.ExecutionTaskStatus;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.execution.aggregate.ExecNode;
import com.dwl.model.domain.execution.aggregate.TaskExecution;
import com.dwl.model.domain.execution.aggregate.TestTask;
import com.dwl.model.domain.execution.port.task.TaskExecutionDispatchPort;
import com.dwl.model.domain.execution.repository.ExecNodeRepository;
import com.dwl.model.domain.execution.repository.TaskExecutionRepository;
import com.dwl.model.domain.execution.repository.TestTaskRepository;
import com.dwl.service.execution.application.command.task.CancelTestTaskCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

import static com.dwl.common.constant.execution.ExecutionConstant.*;

/**
 * 取消测试任务命令处理器
 * <p>
 * 聚合根校验状态流转，仓储以「ID + 允许状态」条件更新兜底并发；
 * 条件更新影响 0 行说明状态已被其他请求推进，返回 3003。
 * 任务取消后同步取消当前执行轮次仍处于非终态的执行记录，正在执行的记录向所属节点
 * 投递取消指令，避免节点继续执行并回传通过结果，出现「任务已取消、执行通过」
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        取消测试任务命令处理器
        
        聚合根校验状态流转，仓储以「ID + 允许状态」条件更新兜底并发；条件更新影响 0 行说明状态已被其他请求推进，返回 3003。任务取消后同步取消当前执行轮次仍处于非终态的执行记录，正在执行的记录向所属节点投递取消指令，避免节点继续执行并回传通过结果
        """)
public class CancelTestTaskCommandHandler {

    private final TestTaskRepository testTaskRepository;
    private final TaskExecutionRepository taskExecutionRepository;
    private final ExecNodeRepository execNodeRepository;
    private final TaskExecutionDispatchPort taskExecutionDispatchPort;

    /**
     * 处理取消测试任务命令
     *
     * @param command 取消测试任务命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(CancelTestTaskCommand command) {
        TestTask testTask = testTaskRepository.findById(command.getTaskId());
        if (Objects.isNull(testTask)) {
            throw new BusinessException(ErrorCode.TASK_NOT_FOUND);
        }
        testTask.cancel();
        boolean updated = testTaskRepository.updateStatusIfCurrent(testTask, TestTask.cancellableStatuses());
        if (!updated) {
            throw new BusinessException(ErrorCode.TASK_STATUS_NOT_ALLOWED, TASK_STATUS_CONFLICT_MESSAGE);
        }
        int cancelled = cancelExecutions(testTask);
        log.info("测试任务已取消：id={}，taskNo={}，取消执行记录数={}",
                testTask.getId(), testTask.getTaskNo(), cancelled);
    }

    /**
     * 取消当前执行轮次仍处于非终态的执行记录
     * <p>
     * 先按「执行记录 ID + 非终态」条件更新，命中后才向节点投递取消指令：
     * 条件更新未命中说明结果已被受理，此时再投递只会与节点结果交叉
     *
     * @param testTask 已取消的任务
     * @return 实际取消的执行记录数
     */
    private int cancelExecutions(TestTask testTask) {
        List<TaskExecution> executions = taskExecutionRepository.findByTaskIdAndAttemptNo(
                testTask.getId(), testTask.getAttemptNo());
        int cancelled = 0;
        for (TaskExecution execution : executions) {
            if (!ACCEPTABLE_STATUSES.contains(execution.getStatus())) {
                continue;
            }
            boolean running = ExecutionTaskStatus.RUNNING.getCode().equals(execution.getStatus());
            Long nodeId = execution.getNodeId();
            execution.cancel();
            if (!taskExecutionRepository.cancelIfActive(execution)) {
                continue;
            }
            cancelled++;
            if (running && Objects.nonNull(nodeId)) {
                notifyNodeCancel(testTask.getId(), execution.getId(), nodeId);
            }
        }
        return cancelled;
    }

    /**
     * 向正在执行该记录的节点投递取消指令
     * <p>
     * 节点缺失时只记录告警：执行记录已置为取消，节点结果会被非终态条件拦下
     *
     * @param taskId      任务 ID
     * @param executionId 执行记录 ID
     * @param nodeId      节点 ID
     */
    private void notifyNodeCancel(Long taskId, Long executionId, Long nodeId) {
        ExecNode node = execNodeRepository.findById(nodeId);
        if (Objects.isNull(node) || Objects.isNull(node.getNodeName()) || node.getNodeName().isBlank()) {
            log.warn("执行节点不存在，取消指令未投递：executionId={}，nodeId={}", executionId, nodeId);
            return;
        }
        taskExecutionDispatchPort.cancel(taskId, executionId, node.getNodeName(), TASK_CANCEL_REASON);
    }
}
