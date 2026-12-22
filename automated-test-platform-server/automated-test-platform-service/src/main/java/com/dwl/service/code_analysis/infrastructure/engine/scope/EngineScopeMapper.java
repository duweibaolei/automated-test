package com.dwl.service.code_analysis.infrastructure.engine.scope;

import com.dwl.common.enums.code_analysis.CodeAnalysisScopeType;
import com.dwl.common.enums.code_analysis.FileChangeType;
import com.dwl.common.enums.code_analysis.impact.ImpactKind;
import com.dwl.grpc.client.engine.EngineFileDiff;
import com.dwl.grpc.client.engine.EngineImpactResult;
import com.dwl.grpc.client.engine.EngineScopeImpact;
import com.dwl.service.code_analysis.application.port.dto.EngineAnalysisResult;

import java.util.*;

import static com.dwl.common.constant.code_analysis.CodeAnalysisConstant.ENGINE_EVIDENCE_CHANGED_FILE_PREFIX;

/**
 * 引擎影响范围到应用层草稿的映射器
 * <p>
 * 负责归一化影响类型、解析变更文件级类型，并兼容前端页面范围被路由路径回填后的依据反查。
 *
 * @Author ByDWL
 */
public final class EngineScopeMapper {

    private EngineScopeMapper() {
    }

    /**
     * 将引擎影响范围映射为应用层草稿
     *
     * @param impactResult 引擎影响分析结果
     * @param fileDiffs    引擎文件差异
     * @return 影响范围草稿列表
     */
    public static List<EngineAnalysisResult.AffectedScopeDraft> map(
            EngineImpactResult impactResult, List<EngineFileDiff> fileDiffs) {
        Map<String, String> changeTypeByPath = changeTypeByPath(fileDiffs);
        List<EngineAnalysisResult.AffectedScopeDraft> scopes = new ArrayList<>();
        for (EngineScopeImpact impact : impactResult.impacts()) {
            String scopeType = impact.scopeType();
            if (scopeType.isBlank()) {
                continue;
            }
            String impactKind = impact.impactKind().isBlank()
                    ? ImpactKind.UNKNOWN.getCode() : impact.impactKind();
            scopes.add(EngineAnalysisResult.AffectedScopeDraft.builder()
                    .scopeType(scopeType)
                    .scopeName(impact.scopeName().isBlank()
                            ? resolveScopeName(scopeType) : impact.scopeName())
                    .scopePath(impact.scopePath())
                    .relatedFiles(impact.relatedFiles())
                    .impactKind(impactKind)
                    .evidence(impact.evidence().isBlank() ? null : impact.evidence())
                    .changeType(ImpactKind.CHANGED_FILE.getCode().equals(impactKind)
                            ? resolveChangedFileType(impact, changeTypeByPath)
                            : FileChangeType.UNKNOWN.getCode())
                    .build());
        }
        return scopes;
    }

    /**
     * 构建变更文件路径到变更类型的映射
     *
     * @param fileDiffs 引擎文件差异
     * @return 路径到归一化变更类型的映射
     */
    private static Map<String, String> changeTypeByPath(List<EngineFileDiff> fileDiffs) {
        Map<String, String> changeTypeByPath = new HashMap<>();
        for (EngineFileDiff fileDiff : fileDiffs) {
            if (fileDiff.filePath().isBlank()) {
                continue;
            }
            changeTypeByPath.put(fileDiff.filePath(), FileChangeType.normalize(fileDiff.changeType()));
        }
        return changeTypeByPath;
    }

    /**
     * 解析变更文件条目的文件变更类型
     * <p>
     * 前端页面范围在代码分析阶段会把 scopePath 回填为前端路由路径，
     * 此时按引擎依据中保留的源码路径反查变更类型，避免退化为 unknown。
     *
     * @param impact           引擎影响范围
     * @param changeTypeByPath 变更文件路径到变更类型的映射
     * @return 文件变更类型
     */
    private static String resolveChangedFileType(EngineScopeImpact impact,
                                                 Map<String, String> changeTypeByPath) {
        String exact = changeTypeByPath.get(impact.scopePath());
        if (Objects.nonNull(exact)) {
            return exact;
        }
        String evidence = impact.evidence();
        if (Objects.isNull(evidence)
                || !evidence.startsWith(ENGINE_EVIDENCE_CHANGED_FILE_PREFIX)) {
            return FileChangeType.UNKNOWN.getCode();
        }
        String remaining = evidence.substring(ENGINE_EVIDENCE_CHANGED_FILE_PREFIX.length());
        for (Map.Entry<String, String> entry : changeTypeByPath.entrySet()) {
            String path = entry.getKey();
            if (remaining.startsWith(path) && isEvidencePathBoundary(remaining, path.length())) {
                return entry.getValue();
            }
        }
        return FileChangeType.UNKNOWN.getCode();
    }

    /**
     * 判断依据中源码路径后是否为结束或分隔符
     *
     * @param evidence 依据文本剩余部分
     * @param index    路径结束位置
     * @return true 表示路径边界完整
     */
    private static boolean isEvidencePathBoundary(String evidence, int index) {
        if (index >= evidence.length()) {
            return true;
        }
        char next = evidence.charAt(index);
        return next == ' ' || next == '；' || next == '（' || next == '[';
    }

    /**
     * 解析影响范围默认名称
     *
     * @param scopeType 范围类型编码
     * @return 范围名称
     */
    private static String resolveScopeName(String scopeType) {
        CodeAnalysisScopeType type = CodeAnalysisScopeType.fromCode(scopeType);
        return Objects.isNull(type) ? scopeType : type.getDescription();
    }
}
