package com.dwl.service.execution.application.service.node;

import com.dwl.common.ddd.ApplicationService;
import com.dwl.common.result.PageResult;
import com.dwl.service.execution.application.command.node.config.UpdateExecScalingConfigCommand;
import com.dwl.service.execution.application.command.node.runtime.ExecNodeHeartbeatCommand;
import com.dwl.service.execution.application.handler.node.command.heartbeat.ExecNodeHeartbeatCommandHandler;
import com.dwl.service.execution.application.handler.node.query.ExecNodeOverviewQueryHandler;
import com.dwl.service.execution.application.handler.node.query.ExecNodePageQueryHandler;
import com.dwl.service.execution.application.handler.node.query.ExecScalingConfigQueryHandler;
import com.dwl.service.execution.application.handler.node.command.config.UpdateExecScalingConfigCommandHandler;
import com.dwl.service.execution.application.query.node.ExecNodeOverviewQuery;
import com.dwl.service.execution.application.query.node.ExecNodePageQuery;
import com.dwl.service.execution.application.vo.node.ExecNodeOverviewVO;
import com.dwl.service.execution.application.vo.node.ExecNodeVO;
import com.dwl.service.execution.application.vo.scaling.ExecScalingConfigVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 执行节点运行时与查询应用服务
 * <p>
 * 负责节点心跳、分页与概览查询以及弹性伸缩配置读取更新的 Handler 编排，不包含业务规则
 *
 * @Author ByDWL
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Schema(description = """
        执行节点运行时与查询应用服务
        
        负责节点心跳、分页与概览查询以及弹性伸缩配置读取更新的 Handler 编排，不包含业务规则
        """)
public class ExecNodeRuntimeService implements ApplicationService {

    /** 协作依赖：{@link ExecNodeHeartbeatCommandHandler} */
    private final ExecNodeHeartbeatCommandHandler execNodeHeartbeatCommandHandler;
    /** 协作依赖：{@link ExecNodePageQueryHandler} */
    private final ExecNodePageQueryHandler execNodePageQueryHandler;
    /** 协作依赖：{@link ExecNodeOverviewQueryHandler} */
    private final ExecNodeOverviewQueryHandler execNodeOverviewQueryHandler;
    /** 协作依赖：{@link ExecScalingConfigQueryHandler} */
    private final ExecScalingConfigQueryHandler execScalingConfigQueryHandler;
    /** 协作依赖：{@link UpdateExecScalingConfigCommandHandler} */
    private final UpdateExecScalingConfigCommandHandler updateExecScalingConfigCommandHandler;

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