package com.dwl.service.execution.application.handler.node;

import com.dwl.model.domain.execution.aggregate.ExecNode;
import com.dwl.model.domain.execution.repository.ExecNodeRepository;
import com.dwl.service.execution.application.command.node.RegisterExecNodeCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * 注册执行节点命令处理器
 * <p>
 * 同一节点名称重复注册时复用原记录，更新地址与能力并刷新心跳，避免产生僵尸节点
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        注册执行节点命令处理器
        
        同一节点名称重复注册时复用原记录，更新地址与能力并刷新心跳，避免产生僵尸节点
        """)
public class RegisterExecNodeCommandHandler {

    private final ExecNodeRepository execNodeRepository;

    /**
     * 处理注册执行节点命令
     *
     * @param command 注册执行节点命令
     * @return 节点 ID
     */
    @Transactional(rollbackFor = Exception.class)
    public Long handle(RegisterExecNodeCommand command) {
        ExecNode existing = execNodeRepository.findByNodeName(command.getNodeName());
        if (Objects.nonNull(existing)) {
            existing.reRegister(command.getNodeHost(), command.getNodePort(),
                    command.getBrowserTypes(), command.getMaxConcurrent());
            execNodeRepository.save(existing);
            log.info("执行节点已重新注册：id={}，name={}", existing.getId(), existing.getNodeName());
            return existing.getId();
        }
        ExecNode node = ExecNode.register(command.getNodeName(), command.getNodeHost(),
                command.getNodePort(), command.getBrowserTypes(), command.getMaxConcurrent());
        execNodeRepository.save(node);
        log.info("执行节点已注册：id={}，name={}", node.getId(), node.getNodeName());
        return node.getId();
    }
}
