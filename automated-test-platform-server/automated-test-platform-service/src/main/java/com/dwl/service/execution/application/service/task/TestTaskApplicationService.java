package com.dwl.service.execution.application.service.task;

import com.dwl.common.ddd.ApplicationService;
import com.dwl.common.result.PageResult;
import com.dwl.service.execution.application.command.lifecycle.PauseTestTaskCommand;
import com.dwl.service.execution.application.command.lifecycle.ResumeTestTaskCommand;
import com.dwl.service.execution.application.command.lifecycle.ToggleTestTaskEnabledCommand;
import com.dwl.service.execution.application.command.rerun.RerunFailedCasesCommand;
import com.dwl.service.execution.application.command.rerun.RerunTestTaskCommand;
import com.dwl.service.execution.application.command.task.CancelTestTaskCommand;
import com.dwl.service.execution.application.command.task.CreateTestTaskCommand;
import com.dwl.service.execution.application.command.task.DeleteTestTaskCommand;
import com.dwl.service.execution.application.command.task.UpdateTestTaskCommand;
import com.dwl.service.execution.application.handler.task.*;
import com.dwl.service.execution.application.query.TestTaskDetailQuery;
import com.dwl.service.execution.application.query.TestTaskPageQuery;
import com.dwl.service.execution.application.vo.task.TaskOverviewVO;
import com.dwl.service.execution.application.vo.task.TestTaskDetailVO;
import com.dwl.service.execution.application.vo.task.TestTaskVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Objects;

/**
 * 测试任务应用服务
 * <p>
 * 执行管控域任务的应用服务入口，Controller 唯一依赖的对象；
 * 写操作走 CommandHandler，读操作走 QueryHandler，自身不含业务规则
 *
 * @Author ByDWL
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Schema(description = """
        测试任务应用服务
        
        执行管控域任务的应用服务入口，Controller 唯一依赖的对象；
        写操作走 CommandHandler，读操作走 QueryHandler，自身不含业务规则
        """)
public class TestTaskApplicationService implements ApplicationService {

    private final CreateTestTaskCommandHandler createTestTaskCommandHandler;
    private final UpdateTestTaskCommandHandler updateTestTaskCommandHandler;
    private final DeleteTestTaskCommandHandler deleteTestTaskCommandHandler;
    private final ToggleTestTaskEnabledCommandHandler toggleTestTaskEnabledCommandHandler;
    private final CancelTestTaskCommandHandler cancelTestTaskCommandHandler;
    private final PauseTestTaskCommandHandler pauseTestTaskCommandHandler;
    private final ResumeTestTaskCommandHandler resumeTestTaskCommandHandler;
    private final RerunTestTaskCommandHandler rerunTestTaskCommandHandler;
    private final RerunFailedCasesCommandHandler rerunFailedCasesCommandHandler;
    private final TestTaskPageQueryHandler testTaskPageQueryHandler;
    private final TestTaskDetailQueryHandler testTaskDetailQueryHandler;
    private final TaskOverviewQueryHandler taskOverviewQueryHandler;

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

    /**
     * 分页查询测试任务
     *
     * @param query 测试任务分页查询
     * @return 分页结果
     */
    public PageResult<TestTaskVO> page(TestTaskPageQuery query) {
        log.info("分页查询测试任务：keyword={}，status={}，triggerSource={}",
                query.getKeyword(), query.getStatus(), query.getTriggerSource());
        return testTaskPageQueryHandler.handle(query);
    }

    /**
     * 查询测试任务详情
     *
     * @param query 测试任务详情查询
     * @return 任务详情
     */
    public TestTaskDetailVO getDetail(TestTaskDetailQuery query) {
        log.info("查询测试任务详情：taskId={}", query.getTaskId());
        return testTaskDetailQueryHandler.handle(query);
    }

    /**
     * 查询任务全局概览
     *
     * @return 按状态统计的任务概览
     */
    public TaskOverviewVO overview() {
        return taskOverviewQueryHandler.handle();
    }
}
