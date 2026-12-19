package com.dwl.service.execution.application.service.node;

import com.dwl.common.ddd.ApplicationService;
import com.dwl.common.result.PageResult;
import com.dwl.service.execution.application.command.node.DeleteExecNodeCommand;
import com.dwl.service.execution.application.command.node.DisableExecNodeCommand;
import com.dwl.service.execution.application.command.node.EnableExecNodeCommand;
import com.dwl.service.execution.application.command.node.RegisterExecNodeCommand;
import com.dwl.service.execution.application.command.node.config.UpdateExecNodeCommand;
import com.dwl.service.execution.application.command.node.config.UpdateExecScalingConfigCommand;
import com.dwl.service.execution.application.command.node.runtime.ExecNodeHeartbeatCommand;
import com.dwl.service.execution.application.handler.node.*;
import com.dwl.service.execution.application.query.ExecNodeOverviewQuery;
import com.dwl.service.execution.application.query.ExecNodePageQuery;
import com.dwl.service.execution.application.vo.node.ExecNodeOverviewVO;
import com.dwl.service.execution.application.vo.node.ExecNodeVO;
import com.dwl.service.execution.application.vo.scaling.ExecScalingConfigVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 执行节点应用服务
 * <p>
 * 执行节点的应用服务入口，Controller 唯一依赖的对象；写操作走 CommandHandler，
 * 读操作走 QueryHandler
 *
 * @Author ByDWL
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Schema(description = """
        执行节点应用服务
        
        执行节点的应用服务入口，Controller 唯一依赖的对象；写操作走 CommandHandler，
        读操作走 QueryHandler
        """)
public class ExecNodeApplicationService implements ApplicationService {

    private final RegisterExecNodeCommandHandler registerExecNodeCommandHandler;
    private final UpdateExecNodeCommandHandler updateExecNodeCommandHandler;
    private final DeleteExecNodeCommandHandler deleteExecNodeCommandHandler;
    private final ExecNodeHeartbeatCommandHandler execNodeHeartbeatCommandHandler;
    private final ExecNodePageQueryHandler execNodePageQueryHandler;
    private final EnableExecNodeCommandHandler enableExecNodeCommandHandler;
    private final DisableExecNodeCommandHandler disableExecNodeCommandHandler;
    private final ExecNodeOverviewQueryHandler execNodeOverviewQueryHandler;
    private final ExecScalingConfigQueryHandler execScalingConfigQueryHandler;
    private final UpdateExecScalingConfigCommandHandler updateExecScalingConfigCommandHandler;

    /**
     * 注册执行节点
     *
     * @param command 注册执行节点命令
     * @return 节点 ID
     */
    public Long register(RegisterExecNodeCommand command) {
        log.info("注册执行节点：name={}，host={}", command.getNodeName(), command.getNodeHost());
        return registerExecNodeCommandHandler.handle(command);
    }

    /**
     * 更新执行节点
     *
     * @param command 更新执行节点命令
     */
    public void update(UpdateExecNodeCommand command) {
        log.info("更新执行节点：nodeId={}，name={}", command.getNodeId(), command.getNodeName());
        updateExecNodeCommandHandler.handle(command);
    }

    /**
     * 删除执行节点
     *
     * @param command 删除执行节点命令
     */
    public void delete(DeleteExecNodeCommand command) {
        log.info("删除执行节点：nodeId={}", command.getNodeId());
        deleteExecNodeCommandHandler.handle(command);
    }

    /**
     * 上报执行节点心跳
     *
     * @param command 执行节点心跳命令
     */
    public void heartbeat(ExecNodeHeartbeatCommand command) {
        log.debug("上报执行节点心跳：nodeId={}", command.getNodeId());
        execNodeHeartbeatCommandHandler.handle(command);
    }

    /**
     * 分页查询执行节点
     *
     * @param query 执行节点分页查询
     * @return 分页结果
     */
    public PageResult<ExecNodeVO> page(ExecNodePageQuery query) {
        log.info("分页查询执行节点：status={}", query.getStatus());
        return execNodePageQueryHandler.handle(query);
    }

    /**
     * 启用执行节点
     *
     * @param command 启用执行节点命令
     */
    public void enable(EnableExecNodeCommand command) {
        log.info("启用执行节点：nodeId={}", command.getNodeId());
        enableExecNodeCommandHandler.handle(command);
    }

    /**
     * 停用执行节点
     *
     * @param command 停用执行节点命令
     */
    public void disable(DisableExecNodeCommand command) {
        log.info("停用执行节点：nodeId={}", command.getNodeId());
        disableExecNodeCommandHandler.handle(command);
    }

    /**
     * 查询执行节点概览
     *
     * @param query 执行节点概览查询
     * @return 执行节点概览
     */
    public ExecNodeOverviewVO overview(ExecNodeOverviewQuery query) {
        log.info("查询执行节点概览");
        return execNodeOverviewQueryHandler.handle(query);
    }

    /**
     * 查询弹性伸缩配置
     *
     * @return 弹性伸缩配置
     */
    public ExecScalingConfigVO scalingConfig() {
        return execScalingConfigQueryHandler.handle();
    }

    /**
     * 更新弹性伸缩配置
     *
     * @param command 更新伸缩配置命令
     */
    public void updateScalingConfig(UpdateExecScalingConfigCommand command) {
        log.info("更新执行节点弹性伸缩配置：min={}，max={}",
                command.getMinInstances(), command.getMaxInstances());
        updateExecScalingConfigCommandHandler.handle(command);
    }
}
