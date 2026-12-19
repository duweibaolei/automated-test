package com.dwl.service.quality.application.handler.report;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.util.BeanCopyUtils;
import com.dwl.dao.quality.mapper.ChangeCaseQualityStatMapper;
import com.dwl.dao.quality.mapper.TestReportMapper;
import com.dwl.model.domain.quality.aggregate.TestReport;
import com.dwl.model.domain.quality.entity.ChangeCaseQualityStat;
import com.dwl.model.domain.quality.port.AnalysisBriefSnapshot;
import com.dwl.model.domain.quality.port.ReportSourcePort;
import com.dwl.service.quality.application.support.PassRateCalculator;
import com.dwl.service.quality.application.vo.ChangeQualityResultVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

/**
 * 变更质量查询处理器
 * <p>
 * CQRS 读操作；返回用例粒度的变更质量，每个分析下挂载具体用例的通过率与缺陷数
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        变更质量查询处理器
        
        CQRS 读操作；返回用例粒度的变更质量，每个分析下挂载具体用例的通过率与缺陷数
        """)
public class ChangeQualityQueryHandler {

    private final TestReportMapper testReportMapper;
    private final ChangeCaseQualityStatMapper changeCaseQualityStatMapper;
    private final ReportSourcePort reportSourcePort;

    /**
     * 处理变更质量查询
     *
     * @param reportId 报告 ID
     * @return 变更质量结果
     */
    public ChangeQualityResultVO handle(Long reportId) {
        TestReport report = testReportMapper.selectById(reportId);
        if (Objects.isNull(report)) {
            throw new BusinessException(ErrorCode.REPORT_NOT_FOUND);
        }
        ChangeQualityResultVO.ChangeOverview emptyOverview = ChangeQualityResultVO.ChangeOverview.builder()
                .analysisTotal(0).changedLines(0).avgPassRate(BigDecimal.ZERO).newDefects(0).build();
        Long analysisId = reportSourcePort.findTaskAnalysisId(report.getTaskId());
        if (Objects.isNull(analysisId)) {
            return ChangeQualityResultVO.builder().items(List.of()).overview(emptyOverview).build();
        }
        List<ChangeCaseQualityStat> rows = changeCaseQualityStatMapper.selectList(
                new LambdaQueryWrapper<ChangeCaseQualityStat>()
                        .eq(ChangeCaseQualityStat::getAnalysisId, analysisId)
                        .eq(ChangeCaseQualityStat::getReportId, reportId)
                        .orderByAsc(ChangeCaseQualityStat::getCaseNo));
        if (rows.isEmpty()) {
            return ChangeQualityResultVO.builder().items(List.of()).overview(emptyOverview).build();
        }
        AnalysisBriefSnapshot brief = reportSourcePort.findAnalysisBrief(analysisId);
        int executionCount = 0;
        int passedCount = 0;
        int defectCount = 0;
        for (ChangeCaseQualityStat row : rows) {
            executionCount += value(row.getExecutionCount());
            passedCount += value(row.getPassedCount());
            defectCount += value(row.getDefectCount());
        }
        BigDecimal passRate = PassRateCalculator.percentage(passedCount, executionCount);
        List<ChangeQualityResultVO.ChangeCaseItem> cases = BeanCopyUtils.copyList(rows,
                ChangeQualityResultVO.ChangeCaseItem.class);
        int addedLines = Objects.isNull(brief) ? 0 : value(brief.additions());
        int deletedLines = Objects.isNull(brief) ? 0 : value(brief.deletions());
        String analysisNo = Objects.isNull(brief) ? String.valueOf(analysisId) : brief.analysisNo();
        String branch = Objects.isNull(brief) ? "" : brief.branch();
        ChangeQualityResultVO.ChangeItem item = ChangeQualityResultVO.ChangeItem.builder()
                .id(analysisId).analysisNo(analysisNo).analysisName(analysisNo)
                .branchName(branch).version("")
                .addedLines(addedLines).deletedLines(deletedLines)
                .codeVolumePercent(BigDecimal.ZERO)
                .newDefects(defectCount).defectSummary("共 " + defectCount + " 个关联缺陷")
                .passRate(passRate).cases(cases)
                .build();
        ChangeQualityResultVO.ChangeOverview overview = ChangeQualityResultVO.ChangeOverview.builder()
                .analysisTotal(1).changedLines(addedLines + deletedLines)
                .avgPassRate(passRate).newDefects(defectCount).build();
        return ChangeQualityResultVO.builder().items(List.of(item)).overview(overview).build();
    }

    /**
     * 空值转 0
     *
     * @param value 计数值
     * @return 非空计数值
     */
    private int value(Integer value) {
        return Objects.isNull(value) ? 0 : value;
    }
}
