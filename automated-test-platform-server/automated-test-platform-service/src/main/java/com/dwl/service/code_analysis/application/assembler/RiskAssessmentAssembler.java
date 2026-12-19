package com.dwl.service.code_analysis.application.assembler;

import com.dwl.common.util.BeanCopyUtils;
import com.dwl.common.util.StringUtils;
import com.dwl.common.util.json.JsonUtils;
import com.dwl.model.domain.code_analysis.aggregate.ChangeAnalysis;
import com.dwl.model.domain.code_analysis.aggregate.GitCommit;
import com.dwl.model.domain.code_analysis.port.AffectedCaseStatistics;
import com.dwl.service.code_analysis.application.vo.RiskAssessmentVO;
import com.dwl.service.code_analysis.application.vo.RiskFactorVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.extern.slf4j.Slf4j;
import tools.jackson.core.type.TypeReference;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import static com.dwl.common.util.number.NumberUtils.nullToZero;

/**
 * 风险评估装配器
 * <p>
 * 查询侧只读取库内已落库的风险分数与风险因素并组装为 VO，
 * 风险评分与因素计算由领域层风险评估值对象在写入侧完成一次
 *
 * @Author ByDWL
 */
@Slf4j
@Schema(description = """
        风险评估装配器
        
        查询侧只读取库内已落库的风险分数与风险因素并组装为 VO，风险评分与因素计算由领域层风险评估值对象在写入侧完成一次
        """)
public final class RiskAssessmentAssembler {

    private RiskAssessmentAssembler() {
    }

    /**
     * 组装风险评估 VO，风险分数与因素直接读取落库结果
     *
     * @param analysis           变更分析聚合根
     * @param commits            关联提交列表，仅用于展示提交信息与历史数据兜底
     * @param affectedScopeCount 影响范围数量
     * @param caseStatistics     受影响用例统计
     * @return 风险评估 VO
     */
    public static RiskAssessmentVO toRiskAssessmentVO(ChangeAnalysis analysis, List<GitCommit> commits,
                                                      int affectedScopeCount,
                                                      AffectedCaseStatistics caseStatistics) {
        CommitSummary commitSummary = summarizeCommits(commits);
        AffectedCaseStatistics cases = Objects.isNull(caseStatistics) ? emptyStatistics() : caseStatistics;

        // 变更规模优先读库内新列；历史数据列为 NULL 时回退到关联提交的真实统计
        int changedFiles = resolveScale(analysis.getChangedFiles(), commitSummary.changedFiles,
                commitSummary.commitCount > 0);
        int additions = resolveScale(analysis.getAdditions(), commitSummary.additions,
                commitSummary.commitCount > 0);
        int deletions = resolveScale(analysis.getDeletions(), commitSummary.deletions,
                commitSummary.commitCount > 0);
        boolean scaleKnown = changedFiles > 0 || additions > 0 || deletions > 0;

        return BeanCopyUtils.copy(analysis, RiskAssessmentVO.class, (source, target) -> {
            target.setAnalysisId(source.getId());
            target.setEffectiveRiskLevel(effectiveRiskLevel(source));
            target.setRiskScoreKnown(Objects.nonNull(source.getRiskScore()));
            target.setRiskFactors(parseRiskFactors(source.getRiskFactors()));
            target.setCommitCount(commitSummary.commitCount);
            target.setLatestCommitHash(commitSummary.latestCommitHash);
            target.setLatestCommitMessage(commitSummary.latestCommitMessage);
            target.setLatestCommitAuthor(commitSummary.latestCommitAuthor);
            target.setLatestCommitTime(commitSummary.latestCommitTime);
            target.setChangedFiles(changedFiles);
            target.setAdditions(additions);
            target.setDeletions(deletions);
            target.setChangeScaleKnown(scaleKnown);
            target.setAffectedScopeCount(affectedScopeCount);
            target.setAffectedCaseCount(cases.getTotal());
            target.setPendingCaseCount(cases.getPending());
            target.setNeedUpdateCount(cases.getNeedUpdate());
            target.setNeedNewCount(cases.getNeedNew());
        });
    }

    /**
     * 解析风险因素 JSON，解析失败按空列表处理
     *
     * @param riskFactorsJson 风险因素 JSON
     * @return 风险因素列表
     */
    public static List<RiskFactorVO> parseRiskFactors(String riskFactorsJson) {
        if (!StringUtils.isNotNull(riskFactorsJson)) {
            return Collections.emptyList();
        }
        try {
            List<RiskFactorVO> factors = JsonUtils.lenientMapper().readValue(riskFactorsJson,
                    new TypeReference<List<RiskFactorVO>>() {
                    });
            return Objects.isNull(factors) ? Collections.emptyList() : factors;
        } catch (Exception exception) {
            log.warn("解析已持久化的风险因素失败，回退为空列表", exception);
            return Collections.emptyList();
        }
    }

    /**
     * 计算生效风险等级，人工调整优先
     *
     * @param analysis 变更分析聚合根
     * @return 生效风险等级
     */
    private static String effectiveRiskLevel(ChangeAnalysis analysis) {
        return StringUtils.isNotNull(analysis.getRiskLevelManual())
                ? analysis.getRiskLevelManual() : analysis.getRiskLevel();
    }

    /**
     * 解析展示用变更规模
     *
     * @param persisted  库内新列值
     * @param derived    关联提交汇总值
     * @param hasDerived 是否存在可用的提交汇总
     * @return 展示用变更规模
     */
    private static int resolveScale(Integer persisted, int derived, boolean hasDerived) {
        if (Objects.nonNull(persisted) && persisted > 0) {
            return persisted;
        }
        if (hasDerived) {
            return derived;
        }
        return Objects.isNull(persisted) ? 0 : persisted;
    }

    /**
     * 汇总提交统计并取最新提交
     *
     * @param commits 关联提交列表
     * @return 提交汇总
     */
    private static CommitSummary summarizeCommits(List<GitCommit> commits) {
        CommitSummary summary = new CommitSummary();
        if (Objects.isNull(commits) || commits.isEmpty()) {
            return summary;
        }

        summary.commitCount = commits.size();
        for (GitCommit commit : commits) {
            if (Objects.isNull(commit)) {
                continue;
            }
            summary.changedFiles += nullToZero(commit.getChangedFiles());
            summary.additions += nullToZero(commit.getAdditions());
            summary.deletions += nullToZero(commit.getDeletions());
        }

        GitCommit latest = null;
        for (GitCommit commit : commits) {
            if (Objects.nonNull(commit) && (Objects.isNull(latest) || isLater(commit, latest))) {
                latest = commit;
            }
        }
        if (Objects.nonNull(latest)) {
            summary.latestCommitHash = latest.getCommitHash();
            summary.latestCommitMessage = latest.getCommitMessage();
            summary.latestCommitAuthor = latest.getAuthorName();
            summary.latestCommitTime = latest.getCommitTime();
        }
        return summary;
    }

    /**
     * 判断提交是否更晚
     *
     * @param candidate 候选提交
     * @param current   当前最新提交
     * @return 是否更晚
     */
    private static boolean isLater(GitCommit candidate, GitCommit current) {
        LocalDateTime candidateTime = candidate.getCommitTime();
        LocalDateTime currentTime = current.getCommitTime();
        if (Objects.nonNull(candidateTime) && Objects.nonNull(currentTime)) {
            return candidateTime.isAfter(currentTime);
        }
        if (Objects.nonNull(candidateTime)) {
            return true;
        }
        if (Objects.nonNull(currentTime)) {
            return false;
        }
        Long candidateId = candidate.getId();
        Long currentId = current.getId();
        return Objects.nonNull(candidateId) && (Objects.isNull(currentId) || candidateId > currentId);
    }

    /**
     * 空用例统计
     *
     * @return 用例统计
     */
    private static AffectedCaseStatistics emptyStatistics() {
        return AffectedCaseStatistics.builder().build();
    }

    /**
     * 提交汇总内部结构
     */
    private static final class CommitSummary {

        private int commitCount;
        private int changedFiles;
        private int additions;
        private int deletions;
        private String latestCommitHash;
        private String latestCommitMessage;
        private String latestCommitAuthor;
        private LocalDateTime latestCommitTime;
    }
}
