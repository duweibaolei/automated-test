package com.dwl.web.execution.controller;

import com.dwl.common.audit.AuditActionParam;
import com.dwl.common.audit.AuditLog;
import com.dwl.common.audit.AuditTargetId;
import com.dwl.common.constant.system.PermissionConstant;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.enums.action.ActionOperation;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.result.PageResult;
import com.dwl.common.result.R;
import com.dwl.service.execution.application.command.lifecycle.PauseTestTaskCommand;
import com.dwl.service.execution.application.command.lifecycle.ResumeTestTaskCommand;
import com.dwl.service.execution.application.command.lifecycle.ToggleTestTaskEnabledCommand;
import com.dwl.service.execution.application.command.rerun.RerunFailedCasesCommand;
import com.dwl.service.execution.application.command.rerun.RerunTestTaskCommand;
import com.dwl.service.execution.application.command.task.CancelTestTaskCommand;
import com.dwl.service.execution.application.command.task.CreateTestTaskCommand;
import com.dwl.service.execution.application.command.task.DeleteTestTaskCommand;
import com.dwl.service.execution.application.command.task.UpdateTestTaskCommand;
import com.dwl.service.execution.application.query.task.TestTaskDetailQuery;
import com.dwl.service.execution.application.query.task.TestTaskPageQuery;
import com.dwl.service.execution.application.service.task.testtask.TestTaskCommandService;
import com.dwl.service.execution.application.service.task.testtask.TestTaskLifecycleService;
import com.dwl.service.execution.application.service.task.testtask.TestTaskQueryService;
import com.dwl.service.execution.application.vo.task.TaskOverviewVO;
import com.dwl.service.execution.application.vo.task.TestTaskDetailVO;
import com.dwl.service.execution.application.vo.task.TestTaskVO;
import com.dwl.web.action.ApiAction;
import com.dwl.web.action.ApiActionProvider;
import com.dwl.web.action.ApiDomain;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Objects;

import static com.dwl.common.constant.common.ActionConstant.TOGGLE_ENABLED;
import static com.dwl.common.constant.common.ActionConstant.TRANSITION;
import static com.dwl.common.constant.common.PageConstant.DEFAULT_PAGE_NUM_VALUE;
import static com.dwl.common.constant.common.PageConstant.DEFAULT_PAGE_SIZE_VALUE;

/**
 * 测试任务控制器
 * <p>
 * 执行管控域任务接口，Controller 按配置、生命周期与查询分组依赖任务应用服务，
 * 不直接注入 Handler / Repository / Mapper；读接口要求 test:task:read，
 * 写接口要求 test:task:write
 *
 * @Author ByDWL
 */
@ApiDomain
@RequiredArgsConstructor
@Tag(name = "测试任务", description = """
        测试任务控制器
        
        执行管控域任务接口，Controller 按配置、生命周期与查询分组依赖任务应用服务，
        不直接注入 Handler / Repository / Mapper；读接口要求 test:task:read，
        写接口要求 test:task:write
        """)
public class TestTaskController implements ApiActionProvider {

    /** 协作依赖：{@link TestTaskCommandService} */
    private final TestTaskCommandService testTaskCommandService;
    /** 协作依赖：{@link TestTaskLifecycleService} */
    private final TestTaskLifecycleService testTaskLifecycleService;
    /** 协作依赖：{@link TestTaskQueryService} */
    private final TestTaskQueryService testTaskQueryService;

    /**
     * 分页查询测试任务
     *
     * @param pageNum       页码
     * @param pageSize      每页条数
     * @param keyword       任务编号或名称关键字
     * @param status        任务状态
     * @param triggerSource 触发来源
     * @return 分页结果
     */
    @ApiAction
    @PreAuthorize(PermissionConstant.HAS_TASK_READ)
    @Operation(summary = "分页查询测试任务", description = "分页查询测试任务，支持编号/名称关键字、状态与触发来源筛选")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "查询成功"),
            @ApiResponse(responseCode = "500", description = "分页参数不合法")
    })
    public R<PageResult<TestTaskVO>> pageTasks(
            @RequestParam(defaultValue = DEFAULT_PAGE_NUM_VALUE) int pageNum,
            @RequestParam(defaultValue = DEFAULT_PAGE_SIZE_VALUE) int pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String triggerSource) {
        TestTaskPageQuery query = TestTaskPageQuery.builder()
                .pageNum(pageNum)
                .pageSize(pageSize)
                .keyword(keyword)
                .status(status)
                .triggerSource(triggerSource)
                .build();
        return R.ok(testTaskQueryService.page(query));
    }

    /**
     * 查询任务全局概览
     *
     * @return 按状态统计的任务概览
     */
    @ApiAction
    @PreAuthorize(PermissionConstant.HAS_TASK_READ)
    @Operation(summary = "查询任务全局概览", description = "按任务状态统计全库任务数量，不受列表分页影响")
    @ApiResponses(@ApiResponse(responseCode = "200", description = "查询成功"))
    public R<TaskOverviewVO> overviewTasks() {
        return R.ok(testTaskQueryService.overview());
    }

    /**
     * 查询测试任务详情
     *
     * @param id 任务 ID
     * @return 任务详情 (含关联用例)
     */
    @ApiAction
    @PreAuthorize(PermissionConstant.HAS_TASK_READ)
    @Operation(summary = "查询测试任务详情", description = "查询测试任务详情，含关联用例清单")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "查询成功"),
            @ApiResponse(responseCode = "500", description = "测试任务不存在")
    })
    public R<TestTaskDetailVO> getTask(
            @RequestParam Long id) {
        return R.ok(testTaskQueryService.getDetail(TestTaskDetailQuery.builder().taskId(id).build()));
    }

    /**
     * 创建测试任务
     * <p>
     * 创建不触发执行，触发由批次 B 的触发接口完成
     *
     * @param command 创建测试任务命令
     * @return 任务 ID，以字符串返回避免雪花 ID 在 JS 端丢精度
     */
    @ApiAction
    @PreAuthorize(PermissionConstant.HAS_TASK_WRITE)
    @AuditLog(module = "execution", action = "task_create", targetType = "test_task")
    @Operation(summary = "创建测试任务", description = "创建测试任务，编号由后端生成，重复用例 ID 会被去重；创建后状态为 pending，不自动触发执行")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "创建成功"),
            @ApiResponse(responseCode = "500", description = "任务名称不合法、未关联用例或关联用例不存在")
    })
    public R<String> createTask(@Valid @RequestBody CreateTestTaskCommand command) {
        return R.ok(String.valueOf(testTaskCommandService.create(command)));
    }

    /**
     * 更新测试任务
     * <p>
     * 仅更新传入的非空字段；CRON 显式传入时校验并立即重算下次触发时间，空串表示清空
     *
     * @param id      任务 ID
     * @param command 更新测试任务命令
     * @return 操作结果
     */
    @ApiAction
    @PreAuthorize(PermissionConstant.HAS_TASK_WRITE)
    @AuditLog(module = "execution", action = "task_update", targetType = "test_task")
    @Operation(summary = "更新测试任务", description = """
            部分更新任务名称、环境、浏览器、并发、重试次数与 CRON；CRON 非法返回 400，
            空串表示清空 CRON 与下次触发时间；不改动触发来源
            """)
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "更新成功"),
            @ApiResponse(responseCode = "500", description = "测试任务不存在或 CRON 非法")
    })
    public R<Void> updateTask(
            @AuditTargetId @RequestParam Long id,
            @Valid @RequestBody UpdateTestTaskCommand command) {
        command.setTaskId(id);
        testTaskCommandService.update(command);
        return R.ok();
    }

    /**
     * 删除测试任务
     * <p>
     * 删除为逻辑删除，已删除任务不再出现在列表与详情中
     *
     * @param id 任务 ID
     * @return 操作结果
     */
    @ApiAction
    @PreAuthorize(PermissionConstant.HAS_TASK_WRITE)
    @AuditLog(module = "execution", action = "task_delete", targetType = "test_task")
    @Operation(summary = "删除测试任务", description = "逻辑删除测试任务；任务不存在返回 3001")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "删除成功"),
            @ApiResponse(responseCode = "500", description = "测试任务不存在")
    })
    public R<Void> deleteTask(
            @AuditTargetId @RequestParam Long id) {
        testTaskCommandService.delete(DeleteTestTaskCommand.builder().taskId(id).build());
        return R.ok();
    }

    /**
     * 切换测试任务启用状态
     *
     * @param id        任务 ID
     * @param operation 启停操作：enable、disable
     * @return 操作结果
     */
    @ApiAction(TOGGLE_ENABLED)
    @PreAuthorize(PermissionConstant.HAS_TASK_WRITE)
    @AuditLog(module = "execution", action = "task", targetType = "test_task")
    @Operation(summary = "切换测试任务启用状态", description = "启用或停用测试任务；停用后定时模板跳过调度，配置与下次触发时间保留")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "操作成功"),
            @ApiResponse(responseCode = "500", description = "测试任务不存在或操作类型不支持")
    })
    public R<Void> toggleTaskEnabled(
            @AuditTargetId @RequestParam Long id,
            @AuditActionParam
            @RequestParam String operation) {
        ActionOperation action = ActionOperation.fromCode(operation);
        boolean enabled = switch (Objects.requireNonNull(action)) {
            case ENABLE -> true;
            case DISABLE -> false;
            default -> throw new BusinessException(ErrorCode.BAD_REQUEST, "不支持的任务启停操作：" + operation);
        };
        testTaskCommandService.toggleEnabled(
                ToggleTestTaskEnabledCommand.builder().taskId(id).enabled(enabled).build());
        return R.ok();
    }

    /**
     * 执行测试任务状态流转
     *
     * @param id        任务 ID
     * @param operation 流转操作：cancel、pause、resume
     * @return 操作结果
     */
    @ApiAction(TRANSITION)
    @PreAuthorize(PermissionConstant.HAS_TASK_WRITE)
    @AuditLog(module = "execution", action = "task", targetType = "test_task")
    @Operation(summary = "执行测试任务状态流转", description = "统一处理任务取消、暂停与恢复；非法状态返回 3003")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "流转成功"),
            @ApiResponse(responseCode = "500", description = "测试任务不存在、当前状态不允许流转或操作类型不支持")
    })
    public R<Void> transitionTask(
            @AuditTargetId @RequestParam Long id,
            @AuditActionParam
            @RequestParam String operation) {
        ActionOperation action = ActionOperation.fromCode(operation);
        switch (Objects.requireNonNull(action)) {
            case CANCEL -> testTaskLifecycleService.cancel(CancelTestTaskCommand.builder().taskId(id).build());
            case PAUSE -> testTaskLifecycleService.pause(PauseTestTaskCommand.builder().taskId(id).build());
            case RESUME -> testTaskLifecycleService.resume(ResumeTestTaskCommand.builder().taskId(id).build());
            default -> throw new BusinessException(ErrorCode.BAD_REQUEST, "不支持的任务流转操作：" + operation);
        }
        return R.ok();
    }

    /**
     * 重新执行测试任务或失败用例
     *
     * @param id          任务 ID
     * @param operation   重跑操作：rerun、rerun_failed
     * @param executionId 执行记录 ID，仅重跑失败用例时可指定
     * @return 任务 ID，以字符串返回避免雪花 ID 在 JS 端丢精度
     */
    @ApiAction("rerun")
    @PreAuthorize(PermissionConstant.HAS_TASK_WRITE)
    @AuditLog(module = "execution", action = "task", targetType = "test_task")
    @Operation(summary = "重新执行测试任务或失败用例", description = "统一处理整任务重跑与失败用例重跑，可按执行记录限定失败用例范围")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "重跑已提交并触发"),
            @ApiResponse(responseCode = "500", description = "任务不存在、状态不允许、执行记录不匹配、无失败用例或操作类型不支持")
    })
    public R<String> rerun(
            @AuditTargetId
            @RequestParam Long id,
            @AuditActionParam
            @RequestParam String operation,
            @RequestParam(required = false) Long executionId) {
        Long taskId = switch (operation) {
            case "rerun" -> testTaskLifecycleService.rerun(
                    RerunTestTaskCommand.builder().taskId(id).build());
            case "rerun_failed" -> testTaskLifecycleService.rerunFailed(
                    RerunFailedCasesCommand.builder().taskId(id).executionId(executionId).build());
            default -> throw new BusinessException(ErrorCode.BAD_REQUEST, "不支持的任务重跑操作：" + operation);
        };
        return R.ok(String.valueOf(taskId));
    }
}
