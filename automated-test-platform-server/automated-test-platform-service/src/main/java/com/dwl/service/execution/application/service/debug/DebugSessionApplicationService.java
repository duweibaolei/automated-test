package com.dwl.service.execution.application.service.debug;

import com.dwl.common.ddd.ApplicationService;
import com.dwl.service.execution.application.command.debug.ContinueDebugSessionCommand;
import com.dwl.service.execution.application.command.debug.CreateDebugSessionCommand;
import com.dwl.service.execution.application.command.debug.NextDebugSessionCommand;
import com.dwl.service.execution.application.command.debug.StopDebugSessionCommand;
import com.dwl.service.execution.application.handler.debug.command.control.ContinueDebugSessionCommandHandler;
import com.dwl.service.execution.application.handler.debug.command.session.CreateDebugSessionCommandHandler;
import com.dwl.service.execution.application.handler.debug.query.DebugSessionDetailQueryHandler;
import com.dwl.service.execution.application.handler.debug.command.control.NextDebugSessionCommandHandler;
import com.dwl.service.execution.application.handler.debug.command.control.StopDebugSessionCommandHandler;
import com.dwl.service.execution.application.query.debug.DebugSessionDetailQuery;
import com.dwl.service.execution.application.vo.debug.DebugSessionDetailVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 单步调试会话应用服务
 * <p>
 * 调试会话的应用服务入口，Controller 唯一依赖的对象；写操作走 CommandHandler，
 * 读操作走 QueryHandler，自身不含业务规则
 *
 * @Author ByDWL
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Schema(description = """
        单步调试会话应用服务
        
        调试会话的应用服务入口，Controller 唯一依赖的对象；写操作走 CommandHandler，
        读操作走 QueryHandler，自身不含业务规则
        """)
public class DebugSessionApplicationService implements ApplicationService {

    /** 协作依赖：{@link CreateDebugSessionCommandHandler} */
    private final CreateDebugSessionCommandHandler createDebugSessionCommandHandler;
    /** 协作依赖：{@link NextDebugSessionCommandHandler} */
    private final NextDebugSessionCommandHandler nextDebugSessionCommandHandler;
    /** 协作依赖：{@link ContinueDebugSessionCommandHandler} */
    private final ContinueDebugSessionCommandHandler continueDebugSessionCommandHandler;
    /** 协作依赖：{@link StopDebugSessionCommandHandler} */
    private final StopDebugSessionCommandHandler stopDebugSessionCommandHandler;
    /** 协作依赖：{@link DebugSessionDetailQueryHandler} */
    private final DebugSessionDetailQueryHandler debugSessionDetailQueryHandler;

    /**
     * 创建单步调试会话
     *
     * @param command 创建单步调试会话命令
     * @return 调试会话 ID
     */
    public Long create(CreateDebugSessionCommand command) {
        log.info("创建调试会话：executionId={}", command.getExecutionId());
        return createDebugSessionCommandHandler.handle(command);
    }

    /**
     * 查询单步调试会话详情
     *
     * @param query 单步调试会话详情查询
     * @return 会话详情
     */
    public DebugSessionDetailVO getDetail(DebugSessionDetailQuery query) {
        log.info("查询调试会话详情：sessionId={}", query.getSessionId());
        return debugSessionDetailQueryHandler.handle(query);
    }

    /**
     * 单步调试下一步
     *
     * @param command 单步调试下一步命令
     */
    public void next(NextDebugSessionCommand command) {
        log.info("调试会话执行下一步：sessionId={}", command.getSessionId());
        nextDebugSessionCommandHandler.handle(command);
    }

    /**
     * 单步调试继续
     *
     * @param command 单步调试继续命令
     */
    public void continueSession(ContinueDebugSessionCommand command) {
        log.info("继续调试会话：sessionId={}", command.getSessionId());
        continueDebugSessionCommandHandler.handle(command);
    }

    /**
     * 停止单步调试
     *
     * @param command 停止单步调试会话命令
     */
    public void stop(StopDebugSessionCommand command) {
        log.info("停止调试会话：sessionId={}", command.getSessionId());
        stopDebugSessionCommandHandler.handle(command);
    }
}
