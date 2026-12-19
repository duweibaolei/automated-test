package com.dwl.dao.quality.infrastructure.acl.source;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.dao.code_analysis.mapper.ChangeAnalysisMapper;
import com.dwl.dao.quality.mapper.DefectRecordMapper;
import com.dwl.model.domain.code_analysis.aggregate.ChangeAnalysis;
import com.dwl.model.domain.quality.aggregate.DefectRecord;
import com.dwl.model.domain.quality.port.AnalysisBriefSnapshot;
import com.dwl.model.domain.quality.port.DefectBriefSnapshot;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Objects;

/**
 * 报告缺陷与变更分析数据源读取器
 * <p>
 * 读取执行记录关联缺陷与变更分析简要信息。
 *
 * @Author ByDWL
 */
@Repository
@RequiredArgsConstructor
@Schema(description = "报告缺陷与变更分析数据源读取器")
public class QualitySourceReader {

    private final DefectRecordMapper defectRecordMapper;
    private final ChangeAnalysisMapper changeAnalysisMapper;

    /**
     * 查询执行记录关联的缺陷
     *
     * @param executionIds 执行记录 ID 集合
     * @return 缺陷简要快照列表
     */
    public List<DefectBriefSnapshot> findDefectsByExecutionIds(Collection<Long> executionIds) {
        if (Objects.isNull(executionIds) || executionIds.isEmpty()) {
            return List.of();
        }
        return defectRecordMapper.selectList(new LambdaQueryWrapper<DefectRecord>()
                        .in(DefectRecord::getExecutionId, executionIds))
                .stream()
                .map(defect -> new DefectBriefSnapshot(defect.getExecutionId(), defect.getCaseId()))
                .toList();
    }

    /**
     * 查询变更分析简要信息
     *
     * @param analysisId 变更分析 ID
     * @return 分析简要快照，不存在返回 null
     */
    public AnalysisBriefSnapshot findAnalysisBrief(Long analysisId) {
        if (Objects.isNull(analysisId)) {
            return null;
        }
        ChangeAnalysis analysis = changeAnalysisMapper.selectById(analysisId);
        if (Objects.isNull(analysis)) {
            return null;
        }
        return new AnalysisBriefSnapshot(analysis.getId(), analysis.getAnalysisNo(),
                analysis.getBranch(), analysis.getAdditions(), analysis.getDeletions());
    }
}
