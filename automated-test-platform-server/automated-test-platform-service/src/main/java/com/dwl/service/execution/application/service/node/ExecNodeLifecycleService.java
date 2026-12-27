package com.dwl.service.execution.application.service.node;

import com.dwl.common.ddd.ApplicationService;
import com.dwl.service.execution.application.command.node.DeleteExecNodeCommand;
import com.dwl.service.execution.application.command.node.DisableExecNodeCommand;
import com.dwl.service.execution.application.command.node.EnableExecNodeCommand;
import com.dwl.service.execution.application.command.node.RegisterExecNodeCommand;
import com.dwl.service.execution.application.command.node.config.UpdateExecNodeCommand;
import com.dwl.service.execution.application.handler.node.command.lifecycle.DeleteExecNodeCommandHandler;
import com.dwl.service.execution.application.handler.node.command.lifecycle.DisableExecNodeCommandHandler;
import com.dwl.service.execution.application.handler.node.command.lifecycle.EnableExecNodeCommandHandler;
import com.dwl.service.execution.application.handler.node.command.lifecycle.RegisterExecNodeCommandHandler;
import com.dwl.service.execution.application.handler.node.command.config.UpdateExecNodeCommandHandler;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 执行节点生命周期应用服务
 * <p>
 * 负责执行节点注册、更新、删除与启停的 CommandHandler 编排，不包含业务规则
 *
 * @Author ByDWL
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Schema(description = """
        执行节点生命周期应用服务
        
        负责执行节点注册、更新、删除与启停的 CommandHandler 编排，不包含业务规则
        """)
public class ExecNodeLifecycleService implements ApplicationService {

    /** 协作依赖：{@link RegisterExecNodeCommandHandler} */
    private final RegisterExecNodeCommandHandler registerExecNodeCommandHandler;
    /** 协作依赖：{@link UpdateExecNodeCommandHandler} */
    private final UpdateExecNodeCommandHandler updateExecNodeCommandHandler;
    /** 协作依赖：{@link DeleteExecNodeCommandHandler} */
    private final DeleteExecNodeCommandHandler deleteExecNodeCommandHandler;
    /** 协作依赖：{@link EnableExecNodeCommandHandler} */
    private final EnableExecNodeCommandHandler enableExecNodeCommandHandler;
    /** 协作依赖：{@link DisableExecNodeCommandHandler} */
    private final DisableExecNodeCommandHandler disableExecNodeCommandHandler;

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
}