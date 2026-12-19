package com.dwl.service.execution.application.handler.node;

import com.dwl.model.domain.execution.repository.ExecNodeRepository;
import com.dwl.service.execution.config.ExecutionProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 执行节点离线扫描器
 * <p>
 * 按固定间隔扫描心跳超时的节点并置为 offline；阈值与扫描间隔均走配置，
 * 默认 90 秒无心跳视为离线，每 30 秒扫描一次
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@Schema(description = """
        执行节点离线扫描器
        
        按固定间隔扫描心跳超时的节点并置为 offline；阈值与扫描间隔均走配置，默认 90 秒无心跳视为离线，每 30 秒扫描一次
        """)
public class ExecNodeOfflineScanner {

    private final ExecNodeRepository execNodeRepository;

    /**
     * 无心跳判定离线的秒数
     */
    private final long offlineSeconds;

    /**
     * 构造函数
     *
     * @param execNodeRepository  执行节点仓储
     * @param executionProperties 执行管控配置
     */
    public ExecNodeOfflineScanner(ExecNodeRepository execNodeRepository,
                                  ExecutionProperties executionProperties) {
        this.execNodeRepository = execNodeRepository;
        this.offlineSeconds = executionProperties.getNodeOfflineSeconds();
    }

    /**
     * 扫描并标记离线节点
     */
    @Scheduled(fixedDelayString = "${atp.execution.node-scan-interval-ms:30000}")
    public void scanOfflineNodes() {
        int marked = execNodeRepository.markOfflineBefore(LocalDateTime.now().minusSeconds(offlineSeconds));
        if (marked > 0) {
            log.warn("执行节点已标记为离线：count={}，thresholdSeconds={}", marked, offlineSeconds);
        }
    }
}
