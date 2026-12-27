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
import com.dwl.service.execution.application.command.node.DeleteExecNodeCommand;
import com.dwl.service.execution.application.command.node.DisableExecNodeCommand;
import com.dwl.service.execution.application.command.node.EnableExecNodeCommand;
import com.dwl.service.execution.application.command.node.RegisterExecNodeCommand;
import com.dwl.service.execution.application.command.node.config.UpdateExecNodeCommand;
import com.dwl.service.execution.application.command.node.config.UpdateExecScalingConfigCommand;
import com.dwl.service.execution.application.command.node.runtime.ExecNodeHeartbeatCommand;
import com.dwl.service.execution.application.query.node.ExecNodeOverviewQuery;
import com.dwl.service.execution.application.query.node.ExecNodePageQuery;
import com.dwl.service.execution.application.service.node.ExecNodeApplicationService;
import com.dwl.service.execution.application.vo.node.ExecNodeOverviewVO;
import com.dwl.service.execution.application.vo.node.ExecNodeVO;
import com.dwl.service.execution.application.vo.scaling.ExecScalingConfigVO;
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
import static com.dwl.common.constant.common.PageConstant.DEFAULT_PAGE_NUM_VALUE;
import static com.dwl.common.constant.common.PageConstant.DEFAULT_PAGE_SIZE_VALUE;

/**
 * 执行节点控制器
 * <p>
 * 执行节点注册、心跳、启停、伸缩配置、概览与查询接口；Controller 只依赖
 * ExecNodeApplicationService，读接口要求 test:task:read，写接口要求 test:task:write
 *
 * @Author ByDWL
 */
@ApiDomain
@RequiredArgsConstructor
@Tag(name = "执行节点", description = """
        执行节点控制器
        
        执行节点注册、心跳、启停、伸缩配置、概览与查询接口；Controller 只依赖
        ExecNodeApplicationService，读接口要求 test:task:read，写接口要求 test:task:write
        """)
public class ExecNodeController implements ApiActionProvider {

    /** 协作依赖：{@link ExecNodeApplicationService} */
    private final ExecNodeApplicationService execNodeApplicationService;

    /**
     * 分页查询执行节点
     *
     * @param pageNum  页码
     * @param pageSize 每页条数
     * @param status   节点状态
     * @return 分页结果
     */
    @ApiAction
    @PreAuthorize(PermissionConstant.HAS_TASK_READ)
    @Operation(summary = "分页查询执行节点", description = "分页查询执行节点，支持按节点状态筛选")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "查询成功"),
            @ApiResponse(responseCode = "500", description = "分页参数不合法")
    })
    public R<PageResult<ExecNodeVO>> pageNodes(
            @RequestParam(defaultValue = DEFAULT_PAGE_NUM_VALUE) int pageNum,
            @RequestParam(defaultValue = DEFAULT_PAGE_SIZE_VALUE) int pageSize,
            @RequestParam(required = false) String status) {
        return R.ok(execNodeApplicationService.page(ExecNodePageQuery.builder()
                .pageNum(pageNum).pageSize(pageSize).status(status).build()));
    }

    /**
     * 注册执行节点
     * <p>
     * 同一节点名称重复注册会更新地址与能力并刷新心跳
     *
     * @param command 注册执行节点命令
     * @return 节点 ID，以字符串返回避免雪花 ID 在 JS 端丢精度
     */
    @ApiAction
    @PreAuthorize(PermissionConstant.HAS_TASK_WRITE)
    @Operation(summary = "注册执行节点", description = "注册执行节点；节点名称已存在时复用原记录并刷新心跳")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "注册成功"),
            @ApiResponse(responseCode = "500", description = "节点参数不合法")
    })
    public R<String> registerNode(@Valid @RequestBody RegisterExecNodeCommand command) {
        return R.ok(String.valueOf(execNodeApplicationService.register(command)));
    }

    /**
     * 更新执行节点
     * <p>
     * 只更新名称、地址、端口、浏览器类型与并发，不改变状态与心跳；节点不存在返回 3007，
     * 名称与其他节点重复返回 400
     *
     * @param id      节点 ID
     * @param command 更新执行节点命令
     * @return 操作结果
     */
    @ApiAction
    @PreAuthorize(PermissionConstant.HAS_TASK_WRITE)
    @AuditLog(module = "execution", action = "node_update", targetType = "exec_node")
    @Operation(summary = "更新执行节点", description = """
            更新节点名称、地址、端口、浏览器类型与最大并发，不改变状态与心跳；
            节点不存在返回 3007，名称与其他节点重复返回 400
            """)
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "更新成功"),
            @ApiResponse(responseCode = "500", description = "节点不存在、名称重复或参数不合法")
    })
    public R<Void> updateNode(
            @AuditTargetId @RequestParam Long id,
            @Valid @RequestBody UpdateExecNodeCommand command) {
        command.setNodeId(id);
        execNodeApplicationService.update(command);
        return R.ok();
    }

    /**
     * 删除执行节点
     * <p>
     * 忙碌节点仍有执行中的任务，拒绝删除；节点不存在返回 3007
     *
     * @param id 节点 ID
     * @return 操作结果
     */
    @ApiAction
    @PreAuthorize(PermissionConstant.HAS_TASK_WRITE)
    @AuditLog(module = "execution", action = "node_delete", targetType = "exec_node")
    @Operation(summary = "删除执行节点", description = "删除执行节点；忙碌节点仍有执行中的任务，返回 400；节点不存在返回 3007")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "删除成功"),
            @ApiResponse(responseCode = "500", description = "节点不存在或仍有执行中的任务")
    })
    public R<Void> deleteNode(
            @AuditTargetId @RequestParam Long id) {
        execNodeApplicationService.delete(DeleteExecNodeCommand.builder().nodeId(id).build());
        return R.ok();
    }

    /**
     * 上报节点心跳
     *
     * @param id 节点 ID
     * @return 操作结果
     */
    @ApiAction
    @PreAuthorize(PermissionConstant.HAS_TASK_WRITE)
    @Operation(summary = "上报执行节点心跳", description = """
            刷新节点最后心跳时间并将非停用节点恢复为 healthy；人工停用的节点只刷新时间，
            保持停用；节点不存在返回 3007
            """)
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "心跳成功"),
            @ApiResponse(responseCode = "500", description = "执行节点不存在")
    })
    public R<Void> heartbeat(
            @RequestParam Long id) {
        execNodeApplicationService.heartbeat(ExecNodeHeartbeatCommand.builder().nodeId(id).build());
        return R.ok();
    }

    /**
     * 切换执行节点启停状态
     *
     * @param id        节点 ID
     * @param operation 启停操作：enable、disable
     * @return 操作结果
     */
    @ApiAction(TOGGLE_ENABLED)
    @PreAuthorize(PermissionConstant.HAS_TASK_WRITE)
    @AuditLog(module = "execution", action = "node", targetType = "exec_node")
    @Operation(summary = "切换执行节点启停状态", description = "启用时恢复为 healthy；停用后节点不参与任务派发，心跳只刷新时间")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "操作成功"),
            @ApiResponse(responseCode = "500", description = "执行节点不存在或操作类型不支持")
    })
    public R<Void> toggleNodeEnabled(
            @AuditTargetId @RequestParam Long id,
            @AuditActionParam
            @RequestParam String operation) {
        ActionOperation action = ActionOperation.fromCode(operation);
        switch (Objects.requireNonNull(action)) {
            case ENABLE -> execNodeApplicationService.enable(EnableExecNodeCommand.builder().nodeId(id).build());
            case DISABLE -> execNodeApplicationService.disable(DisableExecNodeCommand.builder().nodeId(id).build());
            default -> throw new BusinessException(ErrorCode.BAD_REQUEST, "不支持的节点启停操作：" + operation);
        }
        return R.ok();
    }

    /**
     * 查询执行节点概览
     *
     * @return 节点规模、容量、排队与负载
     */
    @ApiAction
    @PreAuthorize(PermissionConstant.HAS_TASK_READ)
    @Operation(summary = "查询执行节点概览", description = "汇总节点总数、健康/停用/离线数、总并发容量、执行中与排队数以及每节点负载")
    @ApiResponses(@ApiResponse(responseCode = "200", description = "查询成功"))
    public R<ExecNodeOverviewVO> overview() {
        return R.ok(execNodeApplicationService.overview(new ExecNodeOverviewQuery()));
    }

    /**
     * 查询弹性伸缩配置
     *
     * @return 最小/最大实例数
     */
    @ApiAction
    @PreAuthorize(PermissionConstant.HAS_TASK_READ)
    @Operation(summary = "查询节点伸缩配置", description = "查询最小/最大实例数，未初始化时返回默认值")
    @ApiResponses(@ApiResponse(responseCode = "200", description = "查询成功"))
    public R<ExecScalingConfigVO> scalingConfig() {
        return R.ok(execNodeApplicationService.scalingConfig());
    }

    /**
     * 更新弹性伸缩配置
     * <p>
     * 实例数需满足 0 <= 最小 <= 最大 <= 100，非法返回 400
     *
     * @param command 更新伸缩配置命令
     * @return 操作结果
     */
    @ApiAction
    @PreAuthorize(PermissionConstant.HAS_TASK_WRITE)
    @AuditLog(module = "execution", action = "node_scaling_config", targetType = "exec_node")
    @Operation(summary = "更新节点伸缩配置", description = "更新最小/最大实例数，需满足 0 <= 最小 <= 最大 <= 100，非法返回 400")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "更新成功"),
            @ApiResponse(responseCode = "500", description = "实例数不合法")
    })
    public R<Void> updateScalingConfig(@Valid @RequestBody UpdateExecScalingConfigCommand command) {
        execNodeApplicationService.updateScalingConfig(command);
        return R.ok();
    }
}
