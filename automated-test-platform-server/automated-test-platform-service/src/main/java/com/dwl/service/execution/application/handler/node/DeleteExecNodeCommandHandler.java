package com.dwl.service.execution.application.handler.node;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.enums.execution.ExecNodeStatus;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.execution.aggregate.ExecNode;
import com.dwl.model.domain.execution.repository.ExecNodeRepository;
import com.dwl.service.execution.application.command.node.DeleteExecNodeCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * 删除执行节点命令处理器
 * <p>
 * 节点不存在返回 3007；忙碌节点仍有执行中的任务，拒绝删除并返回 400
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        删除执行节点命令处理器
        
        节点不存在返回 3007；忙碌节点仍有执行中的任务，拒绝删除并返回 400
        """)
public class DeleteExecNodeCommandHandler {

    private final ExecNodeRepository execNodeRepository;

    /**
     * 处理删除执行节点命令
     *
     * @param command 删除执行节点命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(DeleteExecNodeCommand command) {
        ExecNode node = execNodeRepository.findById(command.getNodeId());
        if (Objects.isNull(node)) {
            throw new BusinessException(ErrorCode.EXEC_NODE_NOT_FOUND);
        }
        if (ExecNodeStatus.BUSY.getCode().equals(node.getStatus())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "节点有执行中的任务，请先停用并等待任务结束");
        }
        execNodeRepository.deleteById(node.getId());
        log.info("执行节点已删除：id={}，name={}", node.getId(), node.getNodeName());
    }
}
