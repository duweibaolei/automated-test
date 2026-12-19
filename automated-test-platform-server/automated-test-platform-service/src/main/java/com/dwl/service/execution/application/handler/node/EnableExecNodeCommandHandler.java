package com.dwl.service.execution.application.handler.node;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.execution.aggregate.ExecNode;
import com.dwl.model.domain.execution.repository.ExecNodeRepository;
import com.dwl.service.execution.application.command.node.EnableExecNodeCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * 启用执行节点命令处理器
 * <p>
 * 仅停用状态的节点恢复为 healthy，其余状态保持不变；节点不存在返回 3007
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        启用执行节点命令处理器
        
        仅停用状态的节点恢复为 healthy，其余状态保持不变；节点不存在返回 3007
        """)
public class EnableExecNodeCommandHandler {

    private final ExecNodeRepository execNodeRepository;

    /**
     * 处理启用执行节点命令
     *
     * @param command 启用执行节点命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(EnableExecNodeCommand command) {
        ExecNode node = execNodeRepository.findById(command.getNodeId());
        if (Objects.isNull(node)) {
            throw new BusinessException(ErrorCode.EXEC_NODE_NOT_FOUND);
        }
        node.enable();
        execNodeRepository.save(node);
        log.info("执行节点已启用：id={}，name={}", node.getId(), node.getNodeName());
    }
}
