package com.dwl.dao.code_analysis.infrastructure.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.dwl.common.enums.code_analysis.AiSummaryStatus;
import com.dwl.dao.code_analysis.mapper.AffectedScopeMapper;
import com.dwl.dao.code_analysis.mapper.ChangeAnalysisCommitMapper;
import com.dwl.dao.code_analysis.mapper.ChangeAnalysisMapper;
import com.dwl.model.domain.code_analysis.aggregate.ChangeAnalysis;
import com.dwl.model.domain.code_analysis.entity.AffectedScope;
import com.dwl.model.domain.code_analysis.entity.ChangeAnalysisCommit;
import com.dwl.model.domain.code_analysis.repository.ChangeAnalysisRepository;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

import static com.dwl.common.constant.code_analysis.CodeAnalysisConstant.*;

/**
 * 变更分析仓储实现
 * <p>
 * 基础设施层，实现领域层定义的 ChangeAnalysisRepository 接口。
 * 保存聚合根时同步持久化聚合内的影响范围与关联提交两个子集合。
 *
 * @Author ByDWL
 */
@Schema(description = """
        变更分析仓储实现
        
        基础设施层，实现领域层定义的 ChangeAnalysisRepository 接口。
        保存聚合根时同步持久化聚合内的影响范围与关联提交两个子集合。
        """)
@Slf4j
@Repository
@RequiredArgsConstructor
public class ChangeAnalysisRepositoryImpl implements ChangeAnalysisRepository {

    private final ChangeAnalysisMapper changeAnalysisMapper;
    private final AffectedScopeMapper affectedScopeMapper;
    private final ChangeAnalysisCommitMapper changeAnalysisCommitMapper;

    /**
     * 根据 ID 查找变更分析
     *
     * @param id 分析 ID
     * @return 变更分析，未找到返回 null
     */
    @Override
    public ChangeAnalysis findById(Long id) {
        return changeAnalysisMapper.selectById(id);
    }

    /**
     * 根据 ID 加载聚合根及其影响范围
     *
     * @param id 分析 ID
     * @return 变更分析，未找到则为 null
     */
    @Override
    public ChangeAnalysis findByIdWithScopes(Long id) {
        ChangeAnalysis changeAnalysis = changeAnalysisMapper.selectById(id);
        if (Objects.isNull(changeAnalysis)) {
            return null;
        }
        changeAnalysis.setAffectedScopes(affectedScopeMapper.selectList(
                new LambdaQueryWrapper<AffectedScope>()
                        .eq(AffectedScope::getAnalysisId, id)
                        .orderByAsc(AffectedScope::getId)));
        return changeAnalysis;
    }

    /**
     * 删除分析的单个影响范围
     *
     * @param analysisId 分析 ID
     * @param scopeId    影响范围 ID
     * @return 删除行数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deleteAffectedScope(Long analysisId, Long scopeId) {
        return affectedScopeMapper.delete(new LambdaQueryWrapper<AffectedScope>()
                .eq(AffectedScope::getAnalysisId, analysisId)
                .eq(AffectedScope::getId, scopeId));
    }

    /**
     * 保存变更分析（新增或更新，含聚合内子实体）
     *
     * @param changeAnalysis 变更分析聚合根
     * @return 保存后的聚合根
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public ChangeAnalysis save(ChangeAnalysis changeAnalysis) {
        // 1. 持久化聚合根
        changeAnalysisMapper.insertOrUpdate(changeAnalysis);

        // 2. 持久化聚合内子实体
        persistAffectedScopes(changeAnalysis);
        persistAnalysisCommits(changeAnalysis);
        return changeAnalysis;
    }

    /**
     * 根据 ID 删除变更分析（逻辑删除）
     *
     * @param id 分析 ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteById(Long id) {
        changeAnalysisMapper.deleteById(id);
    }

    /**
     * 判断变更分析是否存在
     *
     * @param id 分析 ID
     * @return 存在返回 true
     */
    @Override
    public boolean existsById(Long id) {
        return changeAnalysisMapper.exists(
                new LambdaQueryWrapper<ChangeAnalysis>().eq(ChangeAnalysis::getId, id));
    }

    /**
     * 根据分析编号查找变更分析
     *
     * @param analysisNo 分析编号
     * @return 变更分析，未找到则为空
     */
    @Override
    public Optional<ChangeAnalysis> findByAnalysisNo(String analysisNo) {
        LambdaQueryWrapper<ChangeAnalysis> wrapper = new LambdaQueryWrapper<ChangeAnalysis>()
                .eq(ChangeAnalysis::getAnalysisNo, analysisNo);
        return Optional.ofNullable(changeAnalysisMapper.selectOne(wrapper));
    }

    /**
     * 统计指定前缀的分析编号数量
     *
     * @param prefix 分析编号前缀
     * @return 匹配的记录数
     */
    @Override
    public long countByAnalysisNoPrefix(String prefix) {
        LambdaQueryWrapper<ChangeAnalysis> wrapper = new LambdaQueryWrapper<ChangeAnalysis>()
                .likeRight(ChangeAnalysis::getAnalysisNo, prefix);
        Long count = changeAnalysisMapper.selectCount(wrapper);
        return Objects.isNull(count) ? 0L : count;
    }

    /**
     * 查询提交记录已关联的分析 ID
     *
     * @param commitId 提交记录 ID
     * @return 分析 ID，未关联则为空
     */
    @Override
    public Optional<Long> findAnalysisIdByCommitId(Long commitId) {
        LambdaQueryWrapper<ChangeAnalysisCommit> wrapper = new LambdaQueryWrapper<ChangeAnalysisCommit>()
                .eq(ChangeAnalysisCommit::getCommitId, commitId)
                .orderByDesc(ChangeAnalysisCommit::getId);
        return changeAnalysisCommitMapper.selectList(wrapper).stream()
                .findFirst()
                .map(ChangeAnalysisCommit::getAnalysisId);
    }

    /**
     * 统计分析下的影响范围数量
     *
     * @param analysisId 分析 ID
     * @return 影响范围数量
     */
    @Override
    public long countAffectedScopes(Long analysisId) {
        // 符号级条目只用于追溯，不计入真实影响范围数量
        Long count = affectedScopeMapper.selectCount(
                new LambdaQueryWrapper<AffectedScope>()
                        .eq(AffectedScope::getAnalysisId, analysisId)
                        .and(wrapper -> wrapper.isNull(AffectedScope::getImpactKind)
                                .or()
                                .notIn(AffectedScope::getImpactKind,
                                        List.of(IMPACT_KIND_SYMBOL,
                                                IMPACT_KIND_CHANGED_SYMBOL))));
        return Objects.isNull(count) ? 0L : count;
    }

    /**
     * 查询分析关联的变更文件路径
     *
     * @param analysisId 分析 ID
     * @return 变更文件路径列表
     */
    @Override
    public List<String> findChangedFilePaths(Long analysisId) {
        return affectedScopeMapper.selectList(
                        new LambdaQueryWrapper<AffectedScope>()
                                .eq(AffectedScope::getAnalysisId, analysisId)
                                .eq(AffectedScope::getImpactKind, IMPACT_KIND_CHANGED_FILE)
                                .orderByAsc(AffectedScope::getId))
                .stream()
                .map(AffectedScope::getScopePath)
                .filter(path -> Objects.nonNull(path) && !path.isBlank())
                .distinct()
                .collect(Collectors.toList());
    }

    /**
     * 查询分析落库的补丁文本
     *
     * @param analysisId 分析 ID
     * @return 补丁文本，未采集时为 null
     */
    @Override
    public String findDiffPatch(Long analysisId) {
        ChangeAnalysis selected = changeAnalysisMapper.selectOne(
                new LambdaQueryWrapper<ChangeAnalysis>()
                        .select(ChangeAnalysis::getDiffPatch)
                        .eq(ChangeAnalysis::getId, analysisId));
        return Objects.isNull(selected) ? null : selected.getDiffPatch();
    }

    /**
     * 抢占 AI 摘要生成资格
     * <p>
     * 待生成与历史空状态可直接抢占；生成中记录只有超过回收时限才允许抢占，避免消费者崩溃后永久卡住。
     *
     * @param analysisId  分析 ID
     * @param staleBefore 生成中超时阈值
     * @return 更新行数
     */
    @Override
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
    @Override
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
    @Override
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

    /**
     * 持久化影响范围子实体
     *
     * @param changeAnalysis 变更分析聚合根
     */
    private void persistAffectedScopes(ChangeAnalysis changeAnalysis) {
        for (AffectedScope scope : changeAnalysis.getAffectedScopes()) {
            if (Objects.isNull(scope.getId())) {
                // 新增子实体前回填聚合根 ID
                scope.setAnalysisId(changeAnalysis.getId());
            }
            affectedScopeMapper.insertOrUpdate(scope);
        }
    }

    /**
     * 持久化关联提交子实体
     *
     * @param changeAnalysis 变更分析聚合根
     */
    private void persistAnalysisCommits(ChangeAnalysis changeAnalysis) {
        for (ChangeAnalysisCommit relation : changeAnalysis.getAnalysisCommits()) {
            if (Objects.isNull(relation.getId())) {
                relation.setAnalysisId(changeAnalysis.getId());
            }
            changeAnalysisCommitMapper.insertOrUpdate(relation);
        }
    }
}
