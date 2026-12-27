package com.dwl.web.execution.controller;

import com.dwl.common.audit.AuditLog;
import com.dwl.common.constant.system.PermissionConstant;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.result.R;
import com.dwl.service.execution.application.command.debug.ContinueDebugSessionCommand;
import com.dwl.service.execution.application.command.debug.CreateDebugSessionCommand;
import com.dwl.service.execution.application.command.debug.NextDebugSessionCommand;
import com.dwl.service.execution.application.command.debug.StopDebugSessionCommand;
import com.dwl.service.execution.application.query.debug.DebugSessionDetailQuery;
import com.dwl.service.execution.application.service.debug.DebugSessionApplicationService;
import com.dwl.service.execution.application.vo.debug.DebugSessionDetailVO;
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

import static com.dwl.common.constant.common.ActionConstant.CREATE;
import static com.dwl.common.constant.common.ActionConstant.TRANSITION;

/**
 * 调试会话专有动作提供器
 * <p>
 * 创建和详情查询保持独立，下一步、继续和停止合并为统一的会话流转动作。
 *
 * @Author ByDWL
 */
@ApiDomain
@RequiredArgsConstructor
@Tag(name = "调试会话动作", description = """
        调试会话专有动作提供器
        
        创建和详情查询保持独立，下一步、继续和停止合并为统一的会话流转动作。
        """)
public class DebugSessionController implements ApiActionProvider {

    /** 协作依赖：{@link DebugSessionApplicationService} */
    private final DebugSessionApplicationService debugSessionApplicationService;

    /**
     * 创建单步调试会话
     *
     * @param command 创建命令
     * @return 调试会话 ID
     */
    // 待迁移：注解值因编译期常量限制暂保持 ActionConstant.CREATE
    @ApiAction(CREATE)
    @PreAuthorize(PermissionConstant.HAS_TASK_WRITE)
    @AuditLog(module = "execution", action = "debug_start", targetType = "debug_session")
    @Operation(summary = "创建单步调试会话", description = "按用例与执行参数创建调试会话，返回会话 ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "创建成功"),
            @ApiResponse(responseCode = "400", description = "创建参数校验失败")
    })
    public R<String> create(@Valid @RequestBody CreateDebugSessionCommand command) {
        return R.ok(String.valueOf(debugSessionApplicationService.create(command)));
    }

    /**
     * 查询调试会话详情
     *
     * @param id 会话 ID
     * @return 会话详情
     */
    @ApiAction("getDetail")
    @PreAuthorize(PermissionConstant.HAS_TASK_WRITE)
    @Operation(summary = "查询调试会话详情", description = "按会话 ID 返回当前步骤、执行状态与最近一步结果")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "查询成功"),
            @ApiResponse(responseCode = "400", description = "会话 ID 缺失或格式错误")
    })
    public R<DebugSessionDetailVO> getDetail(@RequestParam Long id) {
        return R.ok(debugSessionApplicationService.getDetail(
                DebugSessionDetailQuery.builder().sessionId(id).build()));
    }

    /**
     * 执行调试会话流转
     *
     * @param id        会话 ID
     * @param operation 流转操作：next、continue、stop
     * @return 空响应
     */
    // 待迁移：注解值因编译期常量限制暂保持 ActionConstant.TRANSITION
    @ApiAction(TRANSITION)
    @PreAuthorize(PermissionConstant.HAS_TASK_WRITE)
    @AuditLog(module = "execution", action = "debug_transition", targetType = "debug_session")
    @Operation(summary = "执行调试会话流转", description = "operation 支持 next 单步、continue 继续与 stop 停止，返回空响应")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "流转完成"),
            @ApiResponse(responseCode = "400", description = "不支持的流转操作或会话 ID 缺失")
    })
    public R<Void> transition(@RequestParam Long id, @RequestParam String operation) {
        switch (operation) {
            case "next" -> debugSessionApplicationService.next(
                    NextDebugSessionCommand.builder().sessionId(id).build());
            case "continue" -> debugSessionApplicationService.continueSession(
                    ContinueDebugSessionCommand.builder().sessionId(id).build());
            case "stop" -> debugSessionApplicationService.stop(
                    StopDebugSessionCommand.builder().sessionId(id).build());
            default -> throw new BusinessException(ErrorCode.BAD_REQUEST, "不支持的调试流转操作：" + operation);
        }
        return R.ok();
    }
}
