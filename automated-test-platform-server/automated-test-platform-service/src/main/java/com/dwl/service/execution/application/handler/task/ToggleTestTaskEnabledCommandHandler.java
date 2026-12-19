package com.dwl.service.execution.application.handler.task;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.execution.aggregate.TestTask;
import com.dwl.model.domain.execution.repository.TestTaskRepository;
import com.dwl.service.execution.application.command.lifecycle.ToggleTestTaskEnabledCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * 启停测试任务命令处理器
 * <p>
 * 只切换启用开关，不改动任务状态与下次触发时间；任务不存在时返回 3001
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        启停测试任务命令处理器
        
        只切换启用开关，不改动任务状态与下次触发时间；任务不存在时返回 3001
        """)
public class ToggleTestTaskEnabledCommandHandler {

    private final TestTaskRepository testTaskRepository;

    /**
     * 处理启停测试任务命令
     *
     * @param command 启停测试任务命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(ToggleTestTaskEnabledCommand command) {
        TestTask testTask = testTaskRepository.findById(command.getTaskId());
        if (Objects.isNull(testTask)) {
            throw new BusinessException(ErrorCode.TASK_NOT_FOUND);
        }
        testTask.changeEnabled(command.isEnabled());
        testTaskRepository.save(testTask);
        log.info("测试任务启停状态已变更：id={}，taskNo={}，enabled={}",
                testTask.getId(), testTask.getTaskNo(), command.isEnabled());
    }
}
