package com.dwl.service.execution.application.handler.execution.task;

import com.dwl.model.domain.execution.port.execution.ExecutionArtifactStorage;
import com.dwl.service.execution.config.ExecutionProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

/**
 * 执行产物清理任务
 * <p>
 * 按保留天数定时删除过期的截图与录像，保留天数小于等于 0 时关闭清理
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@Schema(description = """
        执行产物清理任务
        
        按保留天数定时删除过期的截图与录像，保留天数小于等于 0 时关闭清理
        """)
public class ExecutionArtifactCleanupTask {

    /** 协作依赖：{@link ExecutionArtifactStorage} */
    private final ExecutionArtifactStorage executionArtifactStorage;
    /** 协作依赖：{@link long} */
    private final long retentionDays;

    /**
     * 构造函数
     *
     * @param executionArtifactStorage 执行产物存储端口
     * @param executionProperties      执行管控配置
     */
    public ExecutionArtifactCleanupTask(
            ExecutionArtifactStorage executionArtifactStorage,
            ExecutionProperties executionProperties) {
        this.executionArtifactStorage = executionArtifactStorage;
        this.retentionDays = executionProperties.getArtifact().getRetentionDays();
    }

    /**
     * 定时清理过期产物
     */
    @Scheduled(cron = "${atp.execution.artifact.cleanup-cron:0 30 3 * * ?}")
    public void cleanup() {
        cleanupAt(Instant.now());
    }

    /**
     * 在指定时间点执行一次清理
     *
     * @param now 当前时间
     * @return 删除的产物数量
     */
    public int cleanupAt(Instant now) {
        if (retentionDays <= 0) {
            log.debug("执行产物清理已关闭：retentionDays={}", retentionDays);
            return 0;
        }
        int purged = executionArtifactStorage.purgeOlderThan(now.minus(retentionDays, ChronoUnit.DAYS));
        if (purged > 0) {
            log.info("执行产物清理完成：purged={}, retentionDays={}", purged, retentionDays);
        }
        return purged;
    }
}
