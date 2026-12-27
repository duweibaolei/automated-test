package com.dwl.service.execution.application.service.task.testtask;

import com.dwl.common.ddd.ApplicationService;
import com.dwl.service.execution.application.command.lifecycle.ToggleTestTaskEnabledCommand;
import com.dwl.service.execution.application.command.task.CreateTestTaskCommand;
import com.dwl.service.execution.application.command.task.DeleteTestTaskCommand;
import com.dwl.service.execution.application.command.task.UpdateTestTaskCommand;
import com.dwl.service.execution.application.handler.task.command.task.CreateTestTaskCommandHandler;
import com.dwl.service.execution.application.handler.task.command.task.DeleteTestTaskCommandHandler;
import com.dwl.service.execution.application.handler.task.command.toggle.ToggleTestTaskEnabledCommandHandler;
import com.dwl.service.execution.application.handler.task.command.task.UpdateTestTaskCommandHandler;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Objects;

/**
 * 测试任务配置写操作应用服务
 * <p>
 * 执行管控域任务基础配置的写操作入口，负责创建、更新、删除与启停的 CommandHandler 编排，
 * 不包含业务规则；任务生命周期与查询分别由 {@link TestTaskLifecycleService}、
 * {@link TestTaskQueryService} 承担
 *
 * @Author ByDWL
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Schema(description = """
        测试任务配置写操作应用服务
        
        执行管控域任务基础配置的写操作入口，负责创建、更新、删除与启停的 CommandHandler 编排，
        不包含业务规则；任务生命周期与查询分别由 TestTaskLifecycleService、TestTaskQueryService 承担
        """)
public class TestTaskCommandService implements ApplicationService {

    /** 协作依赖：{@link CreateTestTaskCommandHandler} */
    private final CreateTestTaskCommandHandler createTestTaskCommandHandler;
    /** 协作依赖：{@link UpdateTestTaskCommandHandler} */
    private final UpdateTestTaskCommandHandler updateTestTaskCommandHandler;
    /** 协作依赖：{@link DeleteTestTaskCommandHandler} */
    private final DeleteTestTaskCommandHandler deleteTestTaskCommandHandler;
    /** 协作依赖：{@link ToggleTestTaskEnabledCommandHandler} */
    private final ToggleTestTaskEnabledCommandHandler toggleTestTaskEnabledCommandHandler;

    /**
     * 创建测试任务
     *
     * @param command 创建测试任务命令
     * @return 新任务 ID
     */
    public Long create(CreateTestTaskCommand command) {
        log.info("创建测试任务：taskName={}，cases={}",
                command.getTaskName(), Objects.isNull(command.getCaseIds()) ? 0 : command.getCaseIds().size());
        return createTestTaskCommandHandler.handle(command);
    }

    /**
     * 更新测试任务
     *
     * @param command 更新测试任务命令
     */
    public void update(UpdateTestTaskCommand command) {
        log.info("更新测试任务：taskId={}，cron={}", command.getTaskId(), command.getScheduleCron());
        updateTestTaskCommandHandler.handle(command);
    }

    /**
     * 删除测试任务
     *
     * @param command 删除测试任务命令
     */
    public void delete(DeleteTestTaskCommand command) {
        log.info("删除测试任务：taskId={}", command.getTaskId());
        deleteTestTaskCommandHandler.handle(command);
    }

    /**
     * 启停测试任务
     *
     * @param command 启停测试任务命令
     */
    public void toggleEnabled(ToggleTestTaskEnabledCommand command) {
        log.info("启停测试任务：taskId={}，enabled={}", command.getTaskId(), command.isEnabled());
        toggleTestTaskEnabledCommandHandler.handle(command);
    }
}
