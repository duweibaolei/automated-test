package com.dwl.service.execution.application.handler.debug.command.control;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.enums.execution.DebugControlCommand;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.execution.aggregate.DebugSession;
import com.dwl.model.domain.execution.port.debug.DebugControlPort;
import com.dwl.model.domain.execution.repository.DebugSessionRepository;
import com.dwl.service.execution.application.command.debug.ContinueDebugSessionCommand;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

import static com.dwl.common.constant.execution.ExecutionConstant.DEBUG_SESSION_NOT_FOUND_MESSAGE;

/**
 * 单步调试继续命令处理器
 * <p>
 * 仅 PAUSED 会话可执行：先恢复运行并落库，再向节点投递 CONTINUE；其它状态由聚合根拒绝并返回 400
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ContinueDebugSessionCommandHandler {

    /** 协作依赖：{@link DebugSessionRepository} */
    private final DebugSessionRepository debugSessionRepository;
    /** 协作依赖：{@link DebugControlPort} */
    private final DebugControlPort debugControlPort;

    /**
     * 处理单步调试继续命令
     *
     * @param command 单步调试继续命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(ContinueDebugSessionCommand command) {
        DebugSession session = debugSessionRepository.findById(command.getSessionId());
        if (Objects.isNull(session)) {
            throw new BusinessException(ErrorCode.NOT_FOUND, DEBUG_SESSION_NOT_FOUND_MESSAGE);
        }
        session.resume();
        debugSessionRepository.save(session);
        debugControlPort.send(session.getId(), session.getExecutionId(), session.getNodeId(),
                DebugControlCommand.CONTINUE);
        log.info("调试会话继续指令已派发：id={}，nodeId={}",
                session.getId(), session.getNodeId());
    }
}
