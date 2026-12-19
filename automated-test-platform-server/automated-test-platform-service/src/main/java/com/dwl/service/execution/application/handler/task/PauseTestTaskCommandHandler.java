package com.dwl.service.execution.application.handler.task;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.enums.execution.ExecutionTaskStatus;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.execution.aggregate.TestTask;
import com.dwl.model.domain.execution.repository.TestTaskRepository;
import com.dwl.service.execution.application.command.lifecycle.PauseTestTaskCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;
import java.util.Set;

import static com.dwl.common.constant.execution.ExecutionConstant.TASK_STATUS_CONFLICT_MESSAGE;

/**
 * 暂停测试任务命令处理器
 * <p>
 * 仅 running 可暂停；暂停只阻止后续派发，不中断已在执行中的用例记录
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        暂停测试任务命令处理器
        
        仅 running 可暂停；暂停只阻止后续派发，不中断已在执行中的用例记录
        """)
public class PauseTestTaskCommandHandler {

    private final TestTaskRepository testTaskRepository;

    /**
     * 处理暂停测试任务命令
     *
     * @param command 暂停测试任务命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(PauseTestTaskCommand command) {
        TestTask testTask = testTaskRepository.findById(command.getTaskId());
        if (Objects.isNull(testTask)) {
            throw new BusinessException(ErrorCode.TASK_NOT_FOUND);
        }
        testTask.pause();
        boolean updated = testTaskRepository.updateStatusIfCurrent(testTask,
                Set.of(ExecutionTaskStatus.RUNNING.getCode()));
        if (!updated) {
            throw new BusinessException(ErrorCode.TASK_STATUS_NOT_ALLOWED, TASK_STATUS_CONFLICT_MESSAGE);
        }
        log.info("测试任务已暂停：id={}，taskNo={}", testTask.getId(), testTask.getTaskNo());
    }
}
