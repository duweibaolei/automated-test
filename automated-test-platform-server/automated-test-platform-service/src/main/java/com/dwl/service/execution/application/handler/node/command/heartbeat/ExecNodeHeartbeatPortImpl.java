package com.dwl.service.execution.application.handler.node.command.heartbeat;

import com.dwl.model.domain.execution.aggregate.ExecNode;
import com.dwl.model.domain.execution.port.node.ExecNodeHeartbeatData;
import com.dwl.model.domain.execution.port.node.ExecNodeHeartbeatPort;
import com.dwl.model.domain.execution.repository.ExecNodeRepository;
import com.dwl.service.execution.infrastructure.cache.ExecNodeRuntimeCache;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * 执行节点心跳受理实现
 * <p>
 * 按节点名匹配执行域已有的执行节点记录，命中则刷新心跳与在线状态，并把运行态写入 Redis；
 * 未注册节点只记录告警并丢弃，不在心跳链路自动建节点 (缺少主机/端口等注册必填信息)
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        执行节点心跳受理实现
        
        按节点名匹配执行域已有的执行节点记录，命中则刷新心跳与在线状态，并把运行态写入 Redis；未注册节点只记录告警并丢弃，不在心跳链路自动建节点 (缺少主机/端口等注册必填信息)
        """)
public class ExecNodeHeartbeatPortImpl implements ExecNodeHeartbeatPort {

    /** 协作依赖：{@link ExecNodeRepository} */
    private final ExecNodeRepository execNodeRepository;
    /** 协作依赖：{@link ExecNodeRuntimeCache} */
    private final ExecNodeRuntimeCache execNodeRuntimeCache;

    /**
     * 受理一次节点心跳
     *
     * @param heartbeat 心跳数据
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void accept(ExecNodeHeartbeatData heartbeat) {
        ExecNode execNode = execNodeRepository.findByNodeName(heartbeat.nodeName());
        if (Objects.isNull(execNode)) {
            log.warn("收到未注册节点的心跳，已忽略：nodeName={}, event={}, browserType={}",
                    heartbeat.nodeName(), heartbeat.event(), heartbeat.browserType());
            return;
        }

        execNode.heartbeat();
        execNodeRepository.save(execNode);
        execNodeRuntimeCache.refresh(heartbeat.nodeName(), heartbeat);
        log.debug("节点心跳已受理：nodeName={}, event={}, inFlight={}, reportedAt={}",
                heartbeat.nodeName(), heartbeat.event(), heartbeat.inFlight(),
                heartbeat.reportedAt());
    }
}
