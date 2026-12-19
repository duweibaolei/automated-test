package com.dwl.dao.test_management.infrastructure.acl;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.dwl.common.enums.DeletedStatus;
import com.dwl.common.enums.code_analysis.CaseGenerationStatus;
import com.dwl.dao.code_analysis.mapper.ChangeAnalysisMapper;
import com.dwl.model.domain.code_analysis.aggregate.ChangeAnalysis;
import com.dwl.model.domain.code_analysis.port.ChangeCaseGenerationStatePort;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * 变更分析用例生成状态 ACL
 * <p>
 * 实现代码分析域定义的 ChangeCaseGenerationStatePort：用条件 UPDATE 做分析级幂等，只有把 pending 抢占为 generating 的消费者才继续生成，重复投递直接跳过；终态只允许从 generating 迁移，避免覆盖其它路径写入的状态。
 *
 * @Author ByDWL
 */
@Schema(description = """
        变更分析用例生成状态 ACL
        
        实现代码分析域定义的 ChangeCaseGenerationStatePort：用条件 UPDATE 做分析级幂等，只有把 pending 抢占为 generating 的消费者才继续生成，重复投递直接跳过；终态只允许从 generating 迁移，避免覆盖其它路径写入的状态。
        """)
@Slf4j
@Repository
@RequiredArgsConstructor
public class ChangeCaseGenerationStateAcl implements ChangeCaseGenerationStatePort {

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
                        CaseGenerationStatus.GENERATING.getCode());
        int updated = changeAnalysisMapper.update(null, wrapper);
        if (updated == 0) {
            log.info("用例生成已被抢占或分析不存在：analysisId={}", analysisId);
        }
        return updated > 0;
    }

    /**
     * 标记用例生成已完成
     *
     * @param analysisId 分析 ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markGenerated(Long analysisId) {
        markTerminal(analysisId, CaseGenerationStatus.GENERATED);
    }

    /**
     * 标记用例生成已跳过
     *
     * @param analysisId 分析 ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markSkipped(Long analysisId) {
        markTerminal(analysisId, CaseGenerationStatus.SKIPPED);
    }

    /**
     * 标记用例生成失败
     *
     * @param analysisId 分析 ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markFailed(Long analysisId) {
        markTerminal(analysisId, CaseGenerationStatus.FAILED);
    }

    /**
     * 从生成中迁移到终态
     *
     * @param analysisId 分析 ID
     * @param status     终态
     */
    private void markTerminal(Long analysisId, CaseGenerationStatus status) {
        if (Objects.isNull(analysisId)) {
            return;
        }
        LambdaUpdateWrapper<ChangeAnalysis> wrapper = new LambdaUpdateWrapper<ChangeAnalysis>()
                .eq(ChangeAnalysis::getId, analysisId)
                .eq(ChangeAnalysis::getIsDelete, DeletedStatus.NOT_DELETED.getValue())
                .eq(ChangeAnalysis::getCaseGenerationStatus, CaseGenerationStatus.GENERATING.getCode())
                .set(ChangeAnalysis::getCaseGenerationStatus, status.getCode());
        int updated = changeAnalysisMapper.update(null, wrapper);
        if (updated == 0) {
            log.warn("用例生成状态未迁移至 {}，当前状态不是生成中：analysisId={}",
                    status.getCode(), analysisId);
        }
    }
}
