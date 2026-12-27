package com.dwl.dao.code_analysis.infrastructure.repository.support;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.dwl.common.enums.code_analysis.AiSummaryStatus;
import com.dwl.dao.code_analysis.mapper.ChangeAnalysisMapper;
import com.dwl.model.domain.code_analysis.aggregate.ChangeAnalysis;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * 变更分析 AI 摘要状态更新器
 * <p>
 * 负责抢占摘要生成资格、写入摘要结果与不可用状态，使用条件更新保证并发幂等
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ChangeAnalysisAiSummaryUpdater {

    /** 协作依赖：{@link ChangeAnalysisMapper} */
    private final ChangeAnalysisMapper changeAnalysisMapper;

    /**
     * 抢占 AI 摘要生成资格
     * <p>
     * 待生成与历史空状态可直接抢占；生成中记录只有超过回收时限才允许抢占，避免消费者崩溃后永久卡住。
     *
     * @param analysisId  分析 ID
     * @param staleBefore 生成中超时阈值
     * @return 更新行数
     */
    @Transactional(rollbackFor = Exception.class)
    public int claimAiSummaryGeneration(Long analysisId, LocalDateTime staleBefore) {
        LocalDateTime now = LocalDateTime.now();
        LambdaUpdateWrapper<ChangeAnalysis> wrapper = new LambdaUpdateWrapper<ChangeAnalysis>()
                .eq(ChangeAnalysis::getId, analysisId)
                .and(wrapperCondition -> wrapperCondition
                        .isNull(ChangeAnalysis::getAiSummaryStatus)
                        .or()
                        .eq(ChangeAnalysis::getAiSummaryStatus, AiSummaryStatus.PENDING.getCode())
                        .or(generating -> generating
                                .eq(ChangeAnalysis::getAiSummaryStatus, AiSummaryStatus.GENERATING.getCode())
                                .le(ChangeAnalysis::getUpdatedAt, staleBefore)))
                .set(ChangeAnalysis::getAiSummaryStatus, AiSummaryStatus.GENERATING.getCode())
                .set(ChangeAnalysis::getAiSummaryError, null)
                .set(ChangeAnalysis::getUpdatedAt, now);
        return changeAnalysisMapper.update(wrapper);
    }

    /**
     * 待生成状态下写入 AI 变更摘要
     *
     * @param analysisId     分析 ID
     * @param summary        变更摘要
     * @param testSuggestion 测试建议
     * @param source         摘要来源，llm 或 heuristic
     * @return 更新行数
     */
    @Transactional(rollbackFor = Exception.class)
    public int completeAiSummaryIfPending(Long analysisId, String summary, String testSuggestion, String source) {
        LambdaUpdateWrapper<ChangeAnalysis> wrapper = inFlightAiSummaryWrapper(analysisId)
                .set(ChangeAnalysis::getAiSummary, summary)
                .set(ChangeAnalysis::getAiTestSuggestion, testSuggestion)
                .set(ChangeAnalysis::getAiSummaryStatus, AiSummaryStatus.GENERATED.getCode())
                .set(ChangeAnalysis::getAiSummaryError, null)
                .set(ChangeAnalysis::getAiSummarySource, source)
                .set(ChangeAnalysis::getUpdatedAt, LocalDateTime.now());
        return changeAnalysisMapper.update(wrapper);
    }

    /**
     * 待生成状态下标记 AI 摘要不可用
     *
     * @param analysisId 分析 ID
     * @param reason     不可用原因
     * @return 更新行数
     */
    @Transactional(rollbackFor = Exception.class)
    public int markAiSummaryUnavailableIfPending(Long analysisId, String reason) {
        LambdaUpdateWrapper<ChangeAnalysis> wrapper = inFlightAiSummaryWrapper(analysisId)
                .set(ChangeAnalysis::getAiSummaryStatus, AiSummaryStatus.UNAVAILABLE.getCode())
                .set(ChangeAnalysis::getAiSummaryError, reason)
                .set(ChangeAnalysis::getUpdatedAt, LocalDateTime.now());
        return changeAnalysisMapper.update(wrapper);
    }

    /**
     * 构造「生成中或待生成」条件更新包装器
     * <p>
     * 历史数据状态可能为 NULL，与 pending 同等视为可补齐；已抢占为 generating 的记录也允许收口。
     *
     * @param analysisId 分析 ID
     * @return 条件更新包装器
     */
    private LambdaUpdateWrapper<ChangeAnalysis> inFlightAiSummaryWrapper(Long analysisId) {
        return new LambdaUpdateWrapper<ChangeAnalysis>()
                .eq(ChangeAnalysis::getId, analysisId)
                .and(wrapper -> wrapper.isNull(ChangeAnalysis::getAiSummaryStatus)
                        .or()
                        .eq(ChangeAnalysis::getAiSummaryStatus, AiSummaryStatus.PENDING.getCode())
                        .or()
                        .eq(ChangeAnalysis::getAiSummaryStatus, AiSummaryStatus.GENERATING.getCode()));
    }
}