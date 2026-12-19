package com.dwl.service.execution.application.handler.debug;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.enums.execution.DebugControlCommand;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.execution.aggregate.DebugSession;
import com.dwl.model.domain.execution.port.debug.DebugControlPort;
import com.dwl.model.domain.execution.repository.DebugSessionRepository;
import com.dwl.service.execution.application.command.debug.StopDebugSessionCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

import static com.dwl.common.constant.execution.ExecutionConstant.DEBUG_SESSION_NOT_FOUND_MESSAGE;

/**
 * 停止单步调试会话命令处理器
 * <p>
 * 非终态会话置为 STOPPED 并落库后向节点投递 STOP；终态会话直接幂等返回，不重复投递
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        停止单步调试会话命令处理器
        
        非终态会话置为 STOPPED 并落库后向节点投递 STOP；终态会话直接幂等返回，不重复投递
        """)
public class StopDebugSessionCommandHandler {

    private final DebugSessionRepository debugSessionRepository;
    private final DebugControlPort debugControlPort;

    /**
     * 处理停止单步调试会话命令
     *
     * @param command 停止单步调试会话命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(StopDebugSessionCommand command) {
        DebugSession session = debugSessionRepository.findById(command.getSessionId());
        if (Objects.isNull(session)) {
            throw new BusinessException(ErrorCode.NOT_FOUND, DEBUG_SESSION_NOT_FOUND_MESSAGE);
        }
        if (session.isTerminal()) {
            log.info("调试会话已终态，停止请求幂等返回：id={}, status={}",
                    session.getId(), session.getStatus());
            return;
        }
        session.stop();
        debugSessionRepository.save(session);
        debugControlPort.send(session.getId(), session.getExecutionId(), session.getNodeId(),
                DebugControlCommand.STOP);
        log.info("调试会话已停止：id={}，nodeId={}", session.getId(), session.getNodeId());
    }
}
