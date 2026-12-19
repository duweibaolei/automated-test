package com.dwl.service.quality.application.handler.report;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/**
 * 质量日统计刷新调度器
 * <p>
 * 每日凌晨重算前一日快照，兜住「只有缺陷新增/解决、没有报告生成」的日期；
 * 报告生成时也会实时刷新当日快照，两处共用同一覆盖重算逻辑
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        质量日统计刷新调度器
        
        每日凌晨重算前一日快照，兜住「只有缺陷新增/解决、没有报告生成」的日期；报告生成时也会实时刷新当日快照，两处共用同一覆盖重算逻辑
        """)
public class QualityDailyStatsRefreshScheduler {

    private final RefreshDailyQualityStatsCommandHandler refreshDailyQualityStatsCommandHandler;

    /**
     * 重算前一日质量统计
     */
    @Scheduled(cron = "${atp.quality.daily-refresh-cron:0 30 1 * * ?}")
    public void refreshYesterday() {
        LocalDate yesterday = LocalDate.now().minusDays(1);
        log.info("定时刷新质量统计：date={}", yesterday);
        refreshDailyQualityStatsCommandHandler.handle(yesterday);
    }
}
