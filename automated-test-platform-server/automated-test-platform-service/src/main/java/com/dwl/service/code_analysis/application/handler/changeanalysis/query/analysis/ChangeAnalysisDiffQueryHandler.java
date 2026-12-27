package com.dwl.service.code_analysis.application.handler.changeanalysis.query.analysis;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.dao.code_analysis.mapper.ChangeAnalysisMapper;
import com.dwl.model.domain.code_analysis.aggregate.ChangeAnalysis;
import com.dwl.service.code_analysis.application.vo.analysis.ChangeAnalysisDiffVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * 变更分析差异查询处理器
 * <p>
 * CQRS 读操作，直接读取落库的脱敏补丁；分析不存在返回 6001
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ChangeAnalysisDiffQueryHandler {

    /** 协作依赖：{@link ChangeAnalysisMapper} */
    private final ChangeAnalysisMapper changeAnalysisMapper;

    /**
     * 查询变更分析差异
     *
     * @param analysisId 分析 ID
     * @return 差异视图
     */
    public ChangeAnalysisDiffVO handle(Long analysisId) {
        ChangeAnalysis analysis = changeAnalysisMapper.selectById(analysisId);
        if (Objects.isNull(analysis)) {
            throw new BusinessException(ErrorCode.CHANGE_ANALYSIS_NOT_FOUND);
        }
        return ChangeAnalysisDiffVO.builder()
                .diff(Objects.isNull(analysis.getDiffPatch()) ? "" : analysis.getDiffPatch())
                .truncated(Objects.equals(analysis.getDiffPatchTruncated(), 1))
                .build();
    }
}
