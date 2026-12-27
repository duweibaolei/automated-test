package com.dwl.dao.test_management.infrastructure.acl;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.dwl.common.enums.DeletedStatus;
import com.dwl.common.enums.code_analysis.CaseGenerationStatus;
import com.dwl.common.util.StringUtils;
import com.dwl.common.util.text.TextUtils;
import com.dwl.dao.code_analysis.mapper.ChangeAnalysisMapper;
import com.dwl.model.domain.code_analysis.aggregate.ChangeAnalysis;
import com.dwl.model.domain.code_analysis.port.ChangeCaseGenerationStatePort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

import static com.dwl.common.constant.testmanagement.TestManagementConstant.CHANGE_CASE_GENERATION_ERROR_MAX_LENGTH;

/**
 * 变更分析用例生成状态 ACL
 * <p>
 * 实现代码分析域定义的 ChangeCaseGenerationStatePort：用条件 UPDATE 做分析级幂等，只有把 pending 抢占为 generating 的消费者才继续生成，重复投递直接跳过；终态只允许从 generating 迁移，避免覆盖其它路径写入的状态。
 *
 * @Author ByDWL
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class ChangeCaseGenerationStateAcl implements ChangeCaseGenerationStatePort {

    /** 协作依赖：{@link ChangeAnalysisMapper} */
    private final ChangeAnalysisMapper changeAnalysisMapper;

    /**
     * 抢占用例生成状态
     *
     * @param analysisId 分析 ID
     * @return 抢占成功返回 true
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean claim(Long analysisId) {
        if (Objects.isNull(analysisId)) {
            return false;
        }
        LambdaUpdateWrapper<ChangeAnalysis> wrapper = new LambdaUpdateWrapper<ChangeAnalysis>()
                .eq(ChangeAnalysis::getId, analysisId)
                .eq(ChangeAnalysis::getIsDelete, DeletedStatus.NOT_DELETED.getValue())
                .and(inner -> inner.isNull(ChangeAnalysis::getCaseGenerationStatus)
                        .or()
                        .eq(ChangeAnalysis::getCaseGenerationStatus,
                                CaseGenerationStatus.PENDING.getCode()))
                .set(ChangeAnalysis::getCaseGenerationStatus,
                        CaseGenerationStatus.GENERATING.getCode())
                .set(ChangeAnalysis::getCaseGenerationError, null);
        int updated = changeAnalysisMapper.update(wrapper);
        if (updated == 0) {
            log.info("用例生成已被抢占或分析不存在：analysisId={}", analysisId);
        }
        return updated > 0;
    }

    /**
     * 标记用例生成已完成
     *
     * @param analysisId 分析 ID
     * @param warning    部分页面失败时的告警摘要，全部成功时为空
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markGenerated(Long analysisId, String warning) {
        markTerminal(analysisId, CaseGenerationStatus.GENERATED, warning);
    }

    /**
     * 标记用例生成已跳过
     *
     * @param analysisId 分析 ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markSkipped(Long analysisId) {
        markTerminal(analysisId, CaseGenerationStatus.SKIPPED, null);
    }

    /**
     * 标记用例生成失败
     *
     * @param analysisId 分析 ID
     * @param reason     失败原因
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markFailed(Long analysisId, String reason) {
        markTerminal(analysisId, CaseGenerationStatus.FAILED, reason);
    }

    /**
     * 从生成中迁移到终态
     *
     * @param analysisId 分析 ID
     * @param status     终态
     * @param error      失败或部分失败原因
     */
    private void markTerminal(Long analysisId, CaseGenerationStatus status, String error) {
        if (Objects.isNull(analysisId)) {
            return;
        }
        String normalizedError = StringUtils.isNotNull(error)
                ? TextUtils.truncate(error, CHANGE_CASE_GENERATION_ERROR_MAX_LENGTH) : null;
        LambdaUpdateWrapper<ChangeAnalysis> wrapper = new LambdaUpdateWrapper<ChangeAnalysis>()
                .eq(ChangeAnalysis::getId, analysisId)
                .eq(ChangeAnalysis::getIsDelete, DeletedStatus.NOT_DELETED.getValue())
                .eq(ChangeAnalysis::getCaseGenerationStatus, CaseGenerationStatus.GENERATING.getCode())
                .set(ChangeAnalysis::getCaseGenerationStatus, status.getCode())
                .set(ChangeAnalysis::getCaseGenerationError, normalizedError);
        int updated = changeAnalysisMapper.update(wrapper);
        if (updated == 0) {
            log.warn("用例生成状态未迁移至 {}，当前状态不是生成中：analysisId={}",
                    status.getCode(), analysisId);
        }
    }
}