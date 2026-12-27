package com.dwl.web.execution.controller;

import com.dwl.common.constant.system.PermissionConstant;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.result.R;
import com.dwl.service.execution.application.command.lifecycle.TriggerTestTaskCommand;
import com.dwl.service.execution.application.query.debug.ExecutionStepListQuery;
import com.dwl.service.execution.application.query.task.TaskExecutionListQuery;
import com.dwl.service.execution.application.service.task.TaskExecutionApplicationService;
import com.dwl.web.action.ApiAction;
import com.dwl.web.action.ApiActionProvider;
import com.dwl.web.action.ApiDomain;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 任务执行控制器
 * <p>
 * 执行触发与执行结果查询接口；Controller 只依赖 TaskExecutionApplicationService，
 * 触发要求 test:task:write，查询要求 test:task:read
 *
 * @Author ByDWL
 */
@ApiDomain
@RequiredArgsConstructor
@Tag(name = "任务执行", description = """
        任务执行控制器
        
        执行触发与执行结果查询接口；Controller 只依赖 TaskExecutionApplicationService，
        触发要求 test:task:write，查询要求 test:task:read
        """)
public class TaskExecutionController implements ApiActionProvider {

    /** 协作依赖：{@link TaskExecutionApplicationService} */
    private final TaskExecutionApplicationService taskExecutionApplicationService;

    /**
     * 触发测试任务
     * <p>
     * 仅 pending 任务可触发，触发后任务置 running 并为每个关联用例生成一条待执行记录
     *
     * @param id 任务 ID
     * @return 操作结果
     */
    @ApiAction
    @PreAuthorize(PermissionConstant.HAS_TASK_WRITE)
    @Operation(summary = "触发测试任务", description = """
            触发 pending 状态的测试任务并投递执行指令；非 pending 返回 3003，
            关联用例为空返回 3004，用例缺失返回 3005
            """)
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "触发成功"),
            @ApiResponse(responseCode = "500", description = "任务不存在、状态不允许或关联用例不可用")
    })
    public R<Void> trigger(
            @RequestParam Long id) {
        taskExecutionApplicationService.trigger(TriggerTestTaskCommand.builder().taskId(id).build());
        return R.ok();
    }

    /**
     * 查询执行相关读模型
     *
     * @param target   查询对象：executions、steps、logs
     * @param id       任务 ID 或执行记录 ID
     * @param afterSeq 日志起始序号（不含），仅查询日志时使用
     * @param limit    日志最大返回条数，仅查询日志时使用
     * @return 执行记录、步骤结果或执行日志
     */
    @ApiAction("query")
    @PreAuthorize(PermissionConstant.HAS_TASK_READ)
    @Operation(summary = "查询执行相关读模型", description = "统一查询任务执行记录、执行步骤结果和执行过程日志")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "查询成功"),
            @ApiResponse(responseCode = "403", description = "无查询权限"),
            @ApiResponse(responseCode = "500", description = "查询对象、任务或执行记录不存在")
    })
    public R<?> query(
            @RequestParam String target,
            @RequestParam Long id,
            @RequestParam(required = false) Long afterSeq,
            @RequestParam(required = false) Integer limit) {
        return switch (target) {
            case "executions" -> R.ok(taskExecutionApplicationService.listByTask(
                    TaskExecutionListQuery.builder().taskId(id).build()));
            case "steps" -> R.ok(taskExecutionApplicationService.listSteps(
                    ExecutionStepListQuery.builder().executionId(id).build()));
            case "logs" -> R.ok(taskExecutionApplicationService.listLogs(id, afterSeq, limit));
            default -> throw new BusinessException(ErrorCode.BAD_REQUEST, "不支持的执行查询对象：" + target);
        };
    }
}
