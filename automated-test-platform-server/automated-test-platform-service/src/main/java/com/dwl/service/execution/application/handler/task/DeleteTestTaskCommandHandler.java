package com.dwl.service.execution.application.handler.task;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.execution.aggregate.TestTask;
import com.dwl.model.domain.execution.repository.TestTaskRepository;
import com.dwl.service.execution.application.command.task.DeleteTestTaskCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * 删除测试任务命令处理器
 * <p>
 * 删除沿用仓储的逻辑删除能力；任务不存在时返回 3001
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        删除测试任务命令处理器
        
        删除沿用仓储的逻辑删除能力；任务不存在时返回 3001
        """)
public class DeleteTestTaskCommandHandler {

    private final TestTaskRepository testTaskRepository;

    /**
     * 处理删除测试任务命令
     *
     * @param command 删除测试任务命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(DeleteTestTaskCommand command) {
        TestTask testTask = testTaskRepository.findById(command.getTaskId());
        if (Objects.isNull(testTask)) {
            throw new BusinessException(ErrorCode.TASK_NOT_FOUND);
        }
        testTaskRepository.deleteById(testTask.getId());
        log.info("测试任务已删除：id={}，taskNo={}", testTask.getId(), testTask.getTaskNo());
    }
}
