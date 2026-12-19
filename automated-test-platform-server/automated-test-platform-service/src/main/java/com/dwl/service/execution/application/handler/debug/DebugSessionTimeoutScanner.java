package com.dwl.service.execution.application.handler.debug;

import com.dwl.model.domain.execution.aggregate.DebugSession;
import com.dwl.model.domain.execution.repository.DebugSessionRepository;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 单步调试会话超时看门狗
 * <p>
 * 每 15 秒扫描非终态会话，命中以下任一条件即置为 EXPIRED:
 * 超过硬过期时间（默认 30 分钟）、暂停超过 120 秒无操作、运行中超过 90 秒无事件（失联）。
 * 失联判定只在后端完成，不依赖节点自报；每轮扫描结束后批量保存
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@Schema(description = """
        单步调试会话超时看门狗
        
        每 15 秒扫描非终态会话，命中以下任一条件即置为 EXPIRED:超过硬过期时间（默认 30 分钟）、暂停超过 120 秒无操作、运行中超过 90 秒无事件（失联）。失联判定只在后端完成，不依赖节点自报；每轮扫描结束后批量保存
        """)
public class DebugSessionTimeoutScanner {

    /**
     * 暂停无操作超时秒数
     */
    public static final int PAUSED_TIMEOUT_SECONDS = 120;

    /**
     * 运行失联超时秒数
     */
    public static final int LOST_TIMEOUT_SECONDS = 90;

    /**
     * 单会话硬上限分钟数
     */
    public static final int HARD_TIMEOUT_MINUTES = 30;

    private final DebugSessionRepository debugSessionRepository;

    /**
     * 暂停超时秒数
     */
    private final int pausedTimeoutSeconds;

    /**
     * 失联超时秒数
     */
    private final int lostTimeoutSeconds;

    /**
     * 硬上限分钟数
     */
    private final int hardTimeoutMinutes;

    /**
     * 构造函数 (生产默认阈值)
     *
     * @param debugSessionRepository 调试会话仓储
     */
    @Autowired
    public DebugSessionTimeoutScanner(DebugSessionRepository debugSessionRepository) {
        this(debugSessionRepository, PAUSED_TIMEOUT_SECONDS, LOST_TIMEOUT_SECONDS,
                HARD_TIMEOUT_MINUTES);
    }

    /**
     * 构造函数 (可注入阈值，便于测试)
     *
     * @param debugSessionRepository 调试会话仓储
     * @param pausedTimeoutSeconds   暂停超时秒数
     * @param lostTimeoutSeconds     失联超时秒数
     * @param hardTimeoutMinutes     硬上限分钟数
     */
    public DebugSessionTimeoutScanner(DebugSessionRepository debugSessionRepository,
                                      int pausedTimeoutSeconds, int lostTimeoutSeconds,
                                      int hardTimeoutMinutes) {
        this.debugSessionRepository = debugSessionRepository;
        this.pausedTimeoutSeconds = pausedTimeoutSeconds;
        this.lostTimeoutSeconds = lostTimeoutSeconds;
        this.hardTimeoutMinutes = hardTimeoutMinutes;
    }

    /**
     * 定时扫描并过期超时会话
     */
    @Scheduled(fixedDelay = 15000)
    public void scan() {
        scanAt(LocalDateTime.now());
    }

    /**
     * 在指定时间点执行一次扫描
     *
     * @param now 当前时间
     */
    public void scanAt(LocalDateTime now) {
        List<DebugSession> sessions = debugSessionRepository.findNonTerminal();
        List<DebugSession> expired = new ArrayList<>();
        for (DebugSession session : sessions) {
            if (Objects.isNull(session) || session.isTerminal()) {
                continue;
            }
            String reason = detectTimeout(session, now);
            if (Objects.isNull(reason)) {
                continue;
            }
            session.expire();
            expired.add(session);
            log.info("调试会话已过期，原因={}，reason={}：id={}",
                    reason, reason, session.getId());
        }
        if (expired.isEmpty()) {
            return;
        }
        expired.forEach(debugSessionRepository::save);
        log.warn("本轮过期调试会话数：{}", expired.size());
    }

    /**
     * 判定会话命中的超时类型
     * <p>
     * 硬过期优先于暂停空闲与运行失联；硬过期时间为空时按创建时间加默认上限兜底
     *
     * @param session 调试会话
     * @param now     当前时间
     * @return 超时原因，未超时返回 null
     */
    private String detectTimeout(DebugSession session, LocalDateTime now) {
        if (isHardExpired(session, now)) {
            return "hard-timeout";
        }
        if (session.isIdleTimeout(now, pausedTimeoutSeconds)) {
            return "paused-idle-timeout";
        }
        if (session.isLost(now, lostTimeoutSeconds)) {
            return "lost";
        }
        return null;
    }

    /**
     * 判断是否超过硬上限
     *
     * @param session 调试会话
     * @param now     当前时间
     * @return 超过硬上限返回 true
     */
    private boolean isHardExpired(DebugSession session, LocalDateTime now) {
        if (session.isHardExpired(now)) {
            return true;
        }
        if (Objects.nonNull(session.getExpiresAt())) {
            return false;
        }
        LocalDateTime createdAt = session.getCreatedAt();
        return Objects.nonNull(createdAt) && Objects.nonNull(now) && now.isAfter(createdAt.plusMinutes(hardTimeoutMinutes));
    }
}
