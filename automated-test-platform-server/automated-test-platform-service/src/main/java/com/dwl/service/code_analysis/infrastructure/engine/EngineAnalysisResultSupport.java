package com.dwl.service.code_analysis.infrastructure.engine;

import com.dwl.common.enums.code_analysis.RiskLevel;
import com.dwl.common.util.BeanCopyUtils;
import com.dwl.grpc.client.engine.EngineChangedFile;
import com.dwl.grpc.client.engine.EngineFileDiff;
import com.dwl.model.domain.code_analysis.policy.RiskAssessmentPolicy;
import com.dwl.service.code_analysis.application.port.dto.EngineAnalysisRequest;
import com.dwl.service.code_analysis.application.port.dto.EngineAnalysisResult;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 引擎分析结果组装支撑
 * <p>
 * 负责补丁拼接、diff 规模合并、变更文件转换与分析结果装配
 *
 * @Author ByDWL
 */
final class EngineAnalysisResultSupport {

    private EngineAnalysisResultSupport() {
    }

    /**
     * 提取非空白变更文件路径
     *
     * @param fileDiffs 引擎文件差异
     * @return 变更文件路径列表
     */
    static List<String> changedFilePaths(List<EngineFileDiff> fileDiffs) {
        return fileDiffs.stream()
                .map(EngineFileDiff::filePath)
                .filter(path -> !path.isBlank())
                .toList();
    }

    /**
     * 把补丁文本与截断标记写入分析结果
     *
     * @param result             分析结果
     * @param diffPatch          补丁文本
     * @param diffPatchTruncated 是否截断
     * @return 分析结果
     */
    static EngineAnalysisResult withDiffPatch(EngineAnalysisResult result, String diffPatch,
                                              boolean diffPatchTruncated) {
        result.setDiffPatch(diffPatch);
        result.setDiffPatchTruncated(diffPatchTruncated);
        return result;
    }

    /**
     * 按文件拼接补丁文本
     * <p>
     * 引擎返回的片段只有 @@ 头与增删行，这里补上 diff/---/+++ 文件头便于阅读与后续脱敏；
     * 空补丁（二进制或超限整文件丢弃）不参与拼接
     *
     * @param fileDiffs 引擎文件差异
     * @return 合并后的补丁文本，无内容时为空串
     */
    static String buildDiffPatch(List<EngineFileDiff> fileDiffs) {
        StringBuilder builder = new StringBuilder();
        for (EngineFileDiff fileDiff : fileDiffs) {
            String patch = fileDiff.patch();
            String path = fileDiff.filePath();
            if (Objects.isNull(patch) || patch.isEmpty() || Objects.isNull(path) || path.isBlank()) {
                continue;
            }
            builder.append("diff --git a/").append(path).append(" b/").append(path).append('\n');
            builder.append("--- a/").append(path).append('\n');
            builder.append("+++ b/").append(path).append('\n');
            builder.append(patch);
            if (patch.charAt(patch.length() - 1) != '\n') {
                builder.append('\n');
            }
        }
        return builder.toString();
    }

    /**
     * 组装分析结果：风险等级/摘要/测试建议统一由共享策略推导
     *
     * @param request          分析请求，已包含合并后的 diff 规模
     * @param changedFilePaths 变更文件路径
     * @param affectedScopes   影响范围
     * @return 分析结果
     */
    static EngineAnalysisResult buildAnalysisResult(
            EngineAnalysisRequest request,
            List<String> changedFilePaths,
            List<EngineAnalysisResult.AffectedScopeDraft> affectedScopes) {
        RiskLevel riskLevel = RiskAssessmentPolicy.assess(request.getChangedFiles(),
                request.getAdditions(), request.getDeletions());
        return EngineAnalysisResult.builder()
                .riskLevel(riskLevel.getCode())
                .summary(RiskAssessmentPolicy.summary(request.getChangedFiles(),
                        request.getAdditions(), request.getDeletions()))
                .testSuggestion(RiskAssessmentPolicy.suggestion(riskLevel))
                .changedFilePaths(changedFilePaths)
                .changedFiles(request.getChangedFiles())
                .additions(request.getAdditions())
                .deletions(request.getDeletions())
                .affectedScopes(affectedScopes)
                .build();
    }

    /**
     * 转换变更文件明细为引擎查询入参
     *
     * @param fileDiffs 引擎文件差异
     * @return 变更文件明细
     */
    static List<EngineChangedFile> toChangedFiles(List<EngineFileDiff> fileDiffs) {
        List<EngineChangedFile> changedFiles = new ArrayList<>();
        for (EngineFileDiff fileDiff : fileDiffs) {
            if (fileDiff.filePath().isBlank()) {
                continue;
            }
            changedFiles.add(new EngineChangedFile(fileDiff.filePath(),
                    fileDiff.addedLines(), fileDiff.removedLines()));
        }
        return changedFiles;
    }

    /**
     * 合并引擎差异统计到分析请求
     * <p>
     * 引擎未返回差异时沿用调用方提供的统计
     *
     * @param request   原分析请求
     * @param fileDiffs 引擎文件差异列表
     * @return 合并后的分析请求
     */
    static EngineAnalysisRequest mergeScale(EngineAnalysisRequest request, List<EngineFileDiff> fileDiffs) {
        if (fileDiffs.isEmpty()) {
            return request;
        }
        int additions = fileDiffs.stream().mapToInt(EngineFileDiff::additions).sum();
        int deletions = fileDiffs.stream().mapToInt(EngineFileDiff::deletions).sum();
        return BeanCopyUtils.copy(request, EngineAnalysisRequest.class, (source, target) -> {
            target.setChangedFiles(fileDiffs.size());
            target.setAdditions(additions);
            target.setDeletions(deletions);
        });
    }
}