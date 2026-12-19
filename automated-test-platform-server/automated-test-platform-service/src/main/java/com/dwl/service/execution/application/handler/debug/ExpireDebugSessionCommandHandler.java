package com.dwl.service.execution.application.handler.debug;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.execution.aggregate.DebugSession;
import com.dwl.model.domain.execution.repository.DebugSessionRepository;
import com.dwl.service.execution.application.command.debug.expire.ExpireDebugSessionCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

import static com.dwl.common.constant.execution.ExecutionConstant.DEBUG_SESSION_NOT_FOUND_MESSAGE;

/**
 * 过期单步调试会话命令处理器
 * <p>
 * 加载会话后置为 EXPIRED 并保存；终态会话不会被重复过期
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        过期单步调试会话命令处理器
        
        加载会话后置为 EXPIRED 并保存；终态会话不会被重复过期
        """)
public class ExpireDebugSessionCommandHandler {

    private final DebugSessionRepository debugSessionRepository;

    /**
     * 处理过期单步调试会话命令
     *
     * @param command 过期单步调试会话命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(ExpireDebugSessionCommand command) {
        DebugSession session = debugSessionRepository.findById(command.getSessionId());
        if (Objects.isNull(session)) {
            throw new BusinessException(ErrorCode.NOT_FOUND, DEBUG_SESSION_NOT_FOUND_MESSAGE);
        }
        session.expire();
        debugSessionRepository.save(session);
        log.info("调试会话已过期：id={}", session.getId());
    }
}
