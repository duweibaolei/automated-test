package com.dwl.service.execution.application.service.task.testtask;

import com.dwl.common.ddd.ApplicationService;
import com.dwl.service.execution.application.command.lifecycle.PauseTestTaskCommand;
import com.dwl.service.execution.application.command.lifecycle.ResumeTestTaskCommand;
import com.dwl.service.execution.application.command.rerun.RerunFailedCasesCommand;
import com.dwl.service.execution.application.command.rerun.RerunTestTaskCommand;
import com.dwl.service.execution.application.command.task.CancelTestTaskCommand;
import com.dwl.service.execution.application.handler.task.command.task.CancelTestTaskCommandHandler;
import com.dwl.service.execution.application.handler.task.command.run.PauseTestTaskCommandHandler;
import com.dwl.service.execution.application.handler.task.command.run.RerunFailedCasesCommandHandler;
import com.dwl.service.execution.application.handler.task.command.run.RerunTestTaskCommandHandler;
import com.dwl.service.execution.application.handler.task.command.run.ResumeTestTaskCommandHandler;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 测试任务生命周期应用服务
 * <p>
 * 执行管控域任务取消、暂停、恢复与重跑的写操作入口，负责生命周期 CommandHandler 编排，
 * 不包含业务规则；配置维护与查询分别由 {@link TestTaskCommandService}、
 * {@link TestTaskQueryService} 承担
 *
 * @Author ByDWL
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Schema(description = """
        测试任务生命周期应用服务
        
        执行管控域任务取消、暂停、恢复与重跑的写操作入口，负责生命周期 CommandHandler 编排，
        不包含业务规则；配置维护与查询分别由 TestTaskCommandService、TestTaskQueryService 承担
        """)
public class TestTaskLifecycleService implements ApplicationService {

    /** 协作依赖：{@link CancelTestTaskCommandHandler} */
    private final CancelTestTaskCommandHandler cancelTestTaskCommandHandler;
    /** 协作依赖：{@link PauseTestTaskCommandHandler} */
    private final PauseTestTaskCommandHandler pauseTestTaskCommandHandler;
    /** 协作依赖：{@link ResumeTestTaskCommandHandler} */
    private final ResumeTestTaskCommandHandler resumeTestTaskCommandHandler;
    /** 协作依赖：{@link RerunTestTaskCommandHandler} */
    private final RerunTestTaskCommandHandler rerunTestTaskCommandHandler;
    /** 协作依赖：{@link RerunFailedCasesCommandHandler} */
    private final RerunFailedCasesCommandHandler rerunFailedCasesCommandHandler;

    /**
     * 取消测试任务
     *
     * @param command 取消测试任务命令
     */
    public void cancel(CancelTestTaskCommand command) {
        log.info("取消测试任务：taskId={}", command.getTaskId());
        cancelTestTaskCommandHandler.handle(command);
    }

    /**
     * 暂停测试任务
     *
     * @param command 暂停测试任务命令
     */
    public void pause(PauseTestTaskCommand command) {
        log.info("暂停测试任务：taskId={}", command.getTaskId());
        pauseTestTaskCommandHandler.handle(command);
    }

    /**
     * 恢复测试任务
     *
     * @param command 恢复测试任务命令
     */
    public void resume(ResumeTestTaskCommand command) {
        log.info("恢复测试任务：taskId={}", command.getTaskId());
        resumeTestTaskCommandHandler.handle(command);
    }

    /**
     * 重新执行测试任务
     *
     * @param command 重新执行测试任务命令
     * @return 任务 ID
     */
    public Long rerun(RerunTestTaskCommand command) {
        log.info("重新执行测试任务：taskId={}", command.getTaskId());
        return rerunTestTaskCommandHandler.handle(command);
    }

    /**
     * 重跑失败用例
     *
     * @param command 重跑失败用例命令
     * @return 任务 ID
     */
    public Long rerunFailed(RerunFailedCasesCommand command) {
        log.info("重跑失败用例：taskId={}，executionId={}",
                command.getTaskId(), command.getExecutionId());
        return rerunFailedCasesCommandHandler.handle(command);
    }
}
