package com.dwl.service.execution.application.handler.node;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.execution.aggregate.ExecNode;
import com.dwl.model.domain.execution.repository.ExecNodeRepository;
import com.dwl.service.execution.application.command.node.runtime.ExecNodeHeartbeatCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * 执行节点心跳命令处理器
 * <p>
 * 心跳刷新最后活跃时间并将非停用节点恢复为 healthy；人工停用的节点只刷新时间，保持停用；
 * 节点不存在返回 3007
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        执行节点心跳命令处理器
        
        心跳刷新最后活跃时间并将非停用节点恢复为 healthy；人工停用的节点只刷新时间，保持停用；节点不存在返回 3007
        """)
public class ExecNodeHeartbeatCommandHandler {

    private final ExecNodeRepository execNodeRepository;

    /**
     * 处理执行节点心跳命令
     *
     * @param command 执行节点心跳命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(ExecNodeHeartbeatCommand command) {
        ExecNode node = execNodeRepository.findById(command.getNodeId());
        if (Objects.isNull(node)) {
            throw new BusinessException(ErrorCode.EXEC_NODE_NOT_FOUND);
        }
        node.heartbeat();
        execNodeRepository.save(node);
        log.debug("执行节点心跳：id={}，name={}", node.getId(), node.getNodeName());
    }
}
