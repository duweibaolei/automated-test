package com.dwl.service.code_analysis.application.handler.changeanalysis;

import com.dwl.model.domain.code_analysis.aggregate.ChangeAnalysis;
import com.dwl.model.domain.code_analysis.port.ChangeAnalysisSummaryPort;
import com.dwl.model.domain.code_analysis.repository.ChangeAnalysisRepository;
import com.dwl.service.code_analysis.application.port.AiChangeSummaryPort;
import com.dwl.service.code_analysis.application.port.dto.AiChangeSummaryRequest;
import com.dwl.service.code_analysis.application.port.dto.AiChangeSummaryResult;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

import static com.dwl.common.constant.code_analysis.CodeAnalysisConstant.CHANGE_SUMMARY_EMPTY_AI_RESULT_LOG;
import static com.dwl.common.constant.code_analysis.CodeAnalysisConstant.CHANGE_SUMMARY_MISSING_PATHS_LOG;
import static com.dwl.common.util.text.TextUtils.nullToEmpty;
import static com.dwl.common.util.text.TextUtils.truncate;

/**
 * 变更分析摘要补齐处理器
 * <p>
 * 实现模型层端口，在分析已落库后异步补齐 AI 摘要：
 * 已生成则跳过，缺少变更文件或 AI 不可用时只标记不可用原因，不覆盖分析结论；
 * 最终写入使用条件更新，重复投递或并发消费只有一个消费者成功；
 * 调用 AI 前先用 generating 状态抢占，抢占失败直接跳过，避免重复调用模型
 * 本方法不开启事务，避免把 AI 调用包进数据库事务
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        变更分析摘要补齐处理器
        
        实现模型层端口，在分析已落库后异步补齐 AI 摘要：已生成则跳过，缺少变更文件或 AI 不可用时只标记不可用原因，不覆盖分析结论；最终写入使用条件更新，重复投递或并发消费只有一个消费者成功；调用 AI 前先用 generating 状态抢占，抢占失败直接跳过，避免重复调用模型本方法不开启事务，避免把 AI 调用包进数据库事务
        """)
public class ChangeAnalysisSummaryHandler implements ChangeAnalysisSummaryPort {

    /**
     * 不可用原因最大长度，与 ai_summary_error 列宽保持一致
     *
     */
    private static final int MAX_REASON_LENGTH = 500;

    /**
     * 补丁入参最大长度，与 AI 服务 prompt 既有上限一致
     *
     */
    private static final int MAX_DIFF_CONTENT_LENGTH = 8000;

    /**
     * 测试建议分隔符
     *
     */
    private static final String SUGGESTION_SEPARATOR = "\n";

    /**
     * 生成中抢占的超时回收时长（分钟），消费者异常退出后允许重新抢占
     *
     */
    private static final long GENERATING_RECLAIM_MINUTES = 10L;

    private final ChangeAnalysisRepository changeAnalysisRepository;
    private final AiChangeSummaryPort aiChangeSummaryPort;

    /**
     * 为指定分析补齐 AI 变更摘要
     *
     * @param analysisId 分析 ID
     */
    @Override
    public void generateSummary(Long analysisId) {
        if (Objects.isNull(analysisId)) {
            log.warn("跳过 AI 变更摘要：缺少 analysisId");
            return;
        }

        ChangeAnalysis changeAnalysis = changeAnalysisRepository.findById(analysisId);
        if (Objects.isNull(changeAnalysis)) {
            log.warn("跳过 AI 变更摘要：未找到变更分析，analysisId={}", analysisId);
            return;
        }
        if (changeAnalysis.isAiSummaryGenerated()) {
            log.info("跳过 AI 变更摘要：已生成，analysisId={}", analysisId);
            return;
        }

        List<String> changedFiles = changeAnalysisRepository.findChangedFilePaths(analysisId);
        if (changedFiles.isEmpty()) {
            markUnavailable(analysisId, CHANGE_SUMMARY_MISSING_PATHS_LOG);
            return;
        }

        // 先用 generating 抢占，抢占失败说明已有消费者在处理，直接跳过以避免重复调用 AI
        int claimed = changeAnalysisRepository.claimAiSummaryGeneration(
                analysisId, LocalDateTime.now().minusMinutes(GENERATING_RECLAIM_MINUTES));
        if (claimed == 0) {
            log.info("跳过 AI 变更摘要：生成任务已被领取，analysisId={}", analysisId);
            return;
        }

        AiChangeSummaryResult result = aiChangeSummaryPort.generate(AiChangeSummaryRequest.builder()
                .changedFiles(changedFiles)
                .diffContent(resolveDiffContent(analysisId))
                .build());

        if (Objects.nonNull(result) && result.isGenerated()
                && Objects.nonNull(result.getSummary()) && !result.getSummary().isBlank()) {
            int updated = changeAnalysisRepository.completeAiSummaryIfPending(
                    analysisId, result.getSummary(), joinSuggestions(result.getTestSuggestions()),
                    result.getSource());
            log.info("AI 变更摘要已回填：analysisId={}，source={}，updated={}",
                    analysisId, result.getSource(), updated);
            return;
        }

        String reason = Objects.isNull(result) || Objects.isNull(result.getFailureReason()) || result.getFailureReason().isBlank()
                ? CHANGE_SUMMARY_EMPTY_AI_RESULT_LOG
                : result.getFailureReason();
        markUnavailable(analysisId, reason);
    }

    /**
     * 读取并截断补丁文本
     * <p>
     * AI 服务 prompt 对 diff 的既有上限是 8000 字符，这里按同一口径截断；
     * 旧分析没有补丁时返回空串，沿用现有空 diff 降级路径
     *
     * @param analysisId 分析 ID
     * @return 可直接传给 AI 的 diff 文本
     */
    private String resolveDiffContent(Long analysisId) {
        String diffPatch = changeAnalysisRepository.findDiffPatch(analysisId);
        if (Objects.isNull(diffPatch) || diffPatch.isBlank()) {
            return "";
        }
        return diffPatch.length() <= MAX_DIFF_CONTENT_LENGTH
                ? diffPatch
                : diffPatch.substring(0, MAX_DIFF_CONTENT_LENGTH);
    }

    /**
     * 标记摘要不可用
     *
     * @param analysisId 分析 ID
     * @param reason     不可用原因
     */
    private void markUnavailable(Long analysisId, String reason) {
        int updated = changeAnalysisRepository.markAiSummaryUnavailableIfPending(
                analysisId, nullToEmpty(truncate(reason, MAX_REASON_LENGTH)));
        if (updated == 0) {
            log.info("跳过标记 AI 摘要不可用：已处理，analysisId={}", analysisId);
            return;
        }
        log.warn("AI 变更摘要不可用：analysisId={}，reason={}", analysisId, reason);
    }

    /**
     * 拼接测试建议
     *
     * @param suggestions 测试建议列表
     * @return 落库文本
     */
    private String joinSuggestions(List<String> suggestions) {
        if (Objects.isNull(suggestions) || suggestions.isEmpty()) {
            return "";
        }
        return suggestions.stream()
                .filter(suggestion -> Objects.nonNull(suggestion) && !suggestion.isBlank())
                .reduce((left, right) -> left + SUGGESTION_SEPARATOR + right)
                .orElse("");
    }
}
