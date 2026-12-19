package com.dwl.service.execution.application.handler.node;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.execution.aggregate.ExecNode;
import com.dwl.model.domain.execution.repository.ExecNodeRepository;
import com.dwl.service.execution.application.command.node.config.UpdateExecNodeCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * 更新执行节点命令处理器
 * <p>
 * 节点不存在返回 3007；名称与其他节点重复返回 400
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        更新执行节点命令处理器
        
        节点不存在返回 3007；名称与其他节点重复返回 400
        """)
public class UpdateExecNodeCommandHandler {

    private final ExecNodeRepository execNodeRepository;

    /**
     * 处理更新执行节点命令
     *
     * @param command 更新执行节点命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(UpdateExecNodeCommand command) {
        ExecNode node = execNodeRepository.findById(command.getNodeId());
        if (Objects.isNull(node)) {
            throw new BusinessException(ErrorCode.EXEC_NODE_NOT_FOUND);
        }
        ExecNode sameName = execNodeRepository.findByNodeName(command.getNodeName());
        if (Objects.nonNull(sameName) && !Objects.equals(sameName.getId(), node.getId())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "节点名称已存在：" + command.getNodeName());
        }
        node.updateBasicInfo(command.getNodeName(), command.getNodeHost(), command.getNodePort(),
                command.getBrowserTypes(), command.getMaxConcurrent());
        execNodeRepository.save(node);
        log.info("执行节点已更新：id={}，name={}", node.getId(), node.getNodeName());
    }
}
