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
 * 执行节点应用服务
 * <p>
 * 执行节点的应用服务入口，Controller 唯一依赖的对象；生命周期写操作委托
 * {@link ExecNodeLifecycleService}，运行时与查询操作委托 {@link ExecNodeRuntimeService}
 *
 * @Author ByDWL
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Schema(description = """
        执行节点应用服务
        
        执行节点的应用服务入口，Controller 唯一依赖的对象；生命周期写操作委托 ExecNodeLifecycleService，运行时与查询操作委托 ExecNodeRuntimeService
        """)
public class ExecNodeApplicationService implements ApplicationService {

    /** 协作依赖：{@link ExecNodeLifecycleService} */
    private final ExecNodeLifecycleService execNodeLifecycleService;
    /** 协作依赖：{@link ExecNodeRuntimeService} */
    private final ExecNodeRuntimeService execNodeRuntimeService;

    /**
     * 注册执行节点
     *
     * @param command 注册执行节点命令
     * @return 节点 ID
     */
    public Long register(RegisterExecNodeCommand command) {
        return execNodeLifecycleService.register(command);
    }

    /**
     * 更新执行节点
     *
     * @param command 更新执行节点命令
     */
    public void update(UpdateExecNodeCommand command) {
        execNodeLifecycleService.update(command);
    }

    /**
     * 删除执行节点
     *
     * @param command 删除执行节点命令
     */
    public void delete(DeleteExecNodeCommand command) {
        execNodeLifecycleService.delete(command);
    }

    /**
     * 上报执行节点心跳
     *
     * @param command 执行节点心跳命令
     */
    public void heartbeat(ExecNodeHeartbeatCommand command) {
        execNodeRuntimeService.heartbeat(command);
    }

    /**
     * 分页查询执行节点
     *
     * @param query 执行节点分页查询
     * @return 分页结果
     */
    public PageResult<ExecNodeVO> page(ExecNodePageQuery query) {
        return execNodeRuntimeService.page(query);
    }

    /**
     * 启用执行节点
     *
     * @param command 启用执行节点命令
     */
    public void enable(EnableExecNodeCommand command) {
        execNodeLifecycleService.enable(command);
    }

    /**
     * 停用执行节点
     *
     * @param command 停用执行节点命令
     */
    public void disable(DisableExecNodeCommand command) {
        execNodeLifecycleService.disable(command);
    }

    /**
     * 查询执行节点概览
     *
     * @param query 执行节点概览查询
     * @return 执行节点概览
     */
    public ExecNodeOverviewVO overview(ExecNodeOverviewQuery query) {
        return execNodeRuntimeService.overview(query);
    }

    /**
     * 查询弹性伸缩配置
     *
     * @return 弹性伸缩配置
     */
    public ExecScalingConfigVO scalingConfig() {
        return execNodeRuntimeService.scalingConfig();
    }

    /**
     * 更新弹性伸缩配置
     *
     * @param command 更新伸缩配置命令
     */
    public void updateScalingConfig(UpdateExecScalingConfigCommand command) {
        execNodeRuntimeService.updateScalingConfig(command);
    }
}