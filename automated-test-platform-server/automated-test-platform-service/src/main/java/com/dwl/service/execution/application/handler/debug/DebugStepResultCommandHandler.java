package com.dwl.service.execution.application.handler.debug;

import com.dwl.common.enums.execution.DebugEventType;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.execution.aggregate.DebugSession;
import com.dwl.model.domain.execution.port.debug.DebugStepResultData;
import com.dwl.model.domain.execution.port.debug.DebugStepResultPort;
import com.dwl.model.domain.execution.repository.DebugSessionRepository;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * 单步调试结果受理命令处理器
 * <p>
 * 受理节点回传的调试事件并驱动会话状态机：STEP 暂停并保存当前步骤截图，COMPLETED 完成，
 * FAILED 失败，STOPPED 停止，EXPIRED 过期。调试结果只更新调试会话，绝不写入任务执行记录
 * 与执行步骤结果；会话不存在或状态不允许时只记录日志，不抛异常，避免阻塞消息确认
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        单步调试结果受理命令处理器
        
        受理节点回传的调试事件并驱动会话状态机：STEP 暂停并保存当前步骤截图，COMPLETED 完成，FAILED 失败，STOPPED 停止，EXPIRED 过期。调试结果只更新调试会话，绝不写入任务执行记录与执行步骤结果；会话不存在或状态不允许时只记录日志，不抛异常，避免阻塞消息确认
        """)
public class DebugStepResultCommandHandler implements DebugStepResultPort {

    private final DebugSessionRepository debugSessionRepository;

    /**
     * 受理一条单步调试结果
     *
     * @param data 调试结果数据
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void accept(DebugStepResultData data) {
        if (Objects.isNull(data) || Objects.isNull(data.sessionId())) {
            log.warn("调试结果缺少会话 ID, 已忽略");
            return;
        }
        DebugSession session = debugSessionRepository.findById(data.sessionId());
        if (Objects.isNull(session)) {
            log.warn("调试会话不存在，结果已忽略：sessionId={}, event={}",
                    data.sessionId(), data.event());
            return;
        }
        if (session.isTerminal()) {
            // 终态会话不再接受任何事件，重复投递保持幂等
            log.info("调试会话已终态，结果已忽略：sessionId={}, status={}, event={}",
                    session.getId(), session.getStatus(), data.event());
            return;
        }
        if (!DebugEventType.exists(data.event())) {
            log.warn("调试事件类型未知，已忽略：sessionId={}, event={}",
                    session.getId(), data.event());
            return;
        }
        try {
            if (!applyEvent(session, data)) {
                return;
            }
        } catch (BusinessException e) {
            log.warn("调试会话状态不允许该事件，已忽略：sessionId={}, status={}, event={}",
                    session.getId(), session.getStatus(), data.event());
            return;
        }
        session.setLastEventAt(LocalDateTime.now());
        debugSessionRepository.save(session);
        log.info("调试事件已受理：sessionId={}, event={}, status={}, stepOrder={}",
                session.getId(), data.event(), session.getStatus(), session.getCurrentStepOrder());
    }

    /**
     * 按事件驱动会话状态机
     *
     * @param session 调试会话
     * @param data    调试结果数据
     * @return 状态机已推进返回 true
     */
    private boolean applyEvent(DebugSession session, DebugStepResultData data) {
        if (DebugEventType.STEP.getCode().equals(data.event())) {
            if (Objects.isNull(data.stepOrder())) {
                log.warn("单步事件缺少步骤序号，已忽略：sessionId={}", session.getId());
                return false;
            }
            session.pauseAt(data.stepOrder(), data.screenshot());
            return true;
        }
        if (DebugEventType.COMPLETED.getCode().equals(data.event())) {
            session.complete();
            return true;
        }
        if (DebugEventType.FAILED.getCode().equals(data.event())) {
            session.fail(data.errorMessage());
            log.warn("调试执行失败：sessionId={}, stepOrder={}, errorMessage={}",
                    session.getId(), data.stepOrder(), data.errorMessage());
            return true;
        }
        if (DebugEventType.STOPPED.getCode().equals(data.event())) {
            session.stop();
            return true;
        }
        session.expire();
        return true;
    }
}
