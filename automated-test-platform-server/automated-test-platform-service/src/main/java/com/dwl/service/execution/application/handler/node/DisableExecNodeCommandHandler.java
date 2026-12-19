package com.dwl.service.execution.application.handler.node;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.execution.aggregate.ExecNode;
import com.dwl.model.domain.execution.repository.ExecNodeRepository;
import com.dwl.service.execution.application.command.node.DisableExecNodeCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * 停用执行节点命令处理器
 * <p>
 * 人工停用节点后节点不参与派发，心跳只刷新时间而不会恢复状态；节点不存在返回 3007
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        停用执行节点命令处理器
        
        人工停用节点后节点不参与派发，心跳只刷新时间而不会恢复状态；节点不存在返回 3007
        """)
public class DisableExecNodeCommandHandler {

    private final ExecNodeRepository execNodeRepository;

    /**
     * 处理停用执行节点命令
     *
     * @param command 停用执行节点命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(DisableExecNodeCommand command) {
        ExecNode node = execNodeRepository.findById(command.getNodeId());
        if (Objects.isNull(node)) {
            throw new BusinessException(ErrorCode.EXEC_NODE_NOT_FOUND);
        }
        node.disable();
        execNodeRepository.save(node);
        log.info("执行节点已停用：id={}，name={}", node.getId(), node.getNodeName());
    }
}
