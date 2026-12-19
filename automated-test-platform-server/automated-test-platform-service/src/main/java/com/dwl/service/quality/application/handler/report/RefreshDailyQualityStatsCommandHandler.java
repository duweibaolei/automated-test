package com.dwl.service.quality.application.handler.report;

import com.dwl.model.domain.quality.aggregate.QualityDailyStats;
import com.dwl.model.domain.quality.port.DailyQualitySnapshot;
import com.dwl.model.domain.quality.port.ReportSourcePort;
import com.dwl.model.domain.quality.repository.QualityDailyStatsRepository;
import com.dwl.service.quality.application.support.PassRateCalculator;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

import static com.dwl.common.constant.quality.QualityConstant.UNKNOWN_BROWSER_TYPE;
import static com.dwl.common.constant.quality.QualityConstant.UNSPECIFIED_ENV_ID;

/**
 * 质量日统计刷新命令处理器
 * <p>
 * 按任务结束时间归日重算当日快照，按「环境 + 浏览器」维度逐条覆盖，保证重复触发的幂等；
 * 某维度当日无任何执行记录与缺陷变动时跳过该维度
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        质量日统计刷新命令处理器
        
        按任务结束时间归日重算当日快照，按「环境 + 浏览器」维度逐条覆盖，保证重复触发的幂等；某维度当日无任何执行记录与缺陷变动时跳过该维度
        """)
public class RefreshDailyQualityStatsCommandHandler {

    private final QualityDailyStatsRepository qualityDailyStatsRepository;
    private final ReportSourcePort reportSourcePort;

    /**
     * 刷新指定日期的质量统计
     *
     * @param statDate 统计日期
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(LocalDate statDate) {
        if (Objects.isNull(statDate)) {
            return;
        }
        List<DailyQualitySnapshot> snapshots = reportSourcePort.loadDailyStatistics(statDate);
        if (Objects.isNull(snapshots) || snapshots.isEmpty()) {
            log.info("跳过每日质量统计，当日无质量活动：date={}", statDate);
            return;
        }

        int refreshed = 0;
        for (DailyQualitySnapshot snapshot : snapshots) {
            if (isIdle(snapshot)) {
                log.debug("跳过每日质量统计，该维度无质量活动：date={}，envId={}，browser={}",
                        statDate, snapshot.envId(), snapshot.browserType());
                continue;
            }
            Long envId = Objects.isNull(snapshot.envId()) ? UNSPECIFIED_ENV_ID : snapshot.envId();
            String browserType = Objects.isNull(snapshot.browserType())
                    ? UNKNOWN_BROWSER_TYPE : snapshot.browserType();
            BigDecimal passRate = PassRateCalculator.calculate(
                    snapshot.totalPassed(), snapshot.totalFailed());
            QualityDailyStats.Metrics metrics = QualityDailyStats.Metrics.builder()
                    .envName(snapshot.envName())
                    .totalCases(snapshot.totalCases())
                    .totalExecuted(snapshot.totalExecuted())
                    .totalPassed(snapshot.totalPassed())
                    .totalFailed(snapshot.totalFailed())
                    .passRate(passRate)
                    .newDefects(snapshot.newDefects())
                    .resolvedDefects(snapshot.resolvedDefects())
                    .autoCases(snapshot.autoCases())
                    .manualCases(snapshot.manualCases())
                    .hybridCases(snapshot.hybridCases())
                    .build();
            QualityDailyStats stats = qualityDailyStatsRepository.findByDimension(
                    statDate, envId, browserType);
            if (Objects.isNull(stats)) {
                stats = QualityDailyStats.create(statDate, envId, browserType, metrics);
            } else {
                stats.refresh(metrics);
            }
            qualityDailyStatsRepository.save(stats);
            refreshed++;
        }
        log.info("每日质量统计已刷新：date={}，dimensions={}", statDate, refreshed);
    }

    /**
     * 判断单维度当日是否无质量活动
     *
     * @param snapshot 日统计快照
     * @return 无活动返回 true
     */
    private boolean isIdle(DailyQualitySnapshot snapshot) {
        return snapshot.totalExecuted() == 0 && snapshot.totalCases() == 0
                && snapshot.newDefects() == 0 && snapshot.resolvedDefects() == 0;
    }
}
