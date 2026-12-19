package com.dwl.service.quality.application.assembler;

import com.dwl.common.util.BeanCopyUtils;
import com.dwl.model.domain.quality.aggregate.DefectRecord;
import com.dwl.model.domain.quality.aggregate.QualityDailyStats;
import com.dwl.model.domain.quality.aggregate.TestReport;
import com.dwl.model.domain.quality.port.FailedCaseSnapshot;
import com.dwl.service.quality.application.vo.DefectVO;
import com.dwl.service.quality.application.vo.FailedCaseVO;
import com.dwl.service.quality.application.vo.QualityTrendVO;
import com.dwl.service.quality.application.vo.TestReportVO;
import io.swagger.v3.oas.annotations.media.Schema;

import static com.dwl.common.constant.CommonConstant.UTILITY_CLASS_INSTANTIATION_MESSAGE;

/**
 * 质量报表视图对象装配器
 *
 * @Author ByDWL
 */
@Schema(description = "质量报表视图对象装配器")
public final class ReportVoAssembler {

    /**
     * 私有构造函数，防止实例化
     */
    private ReportVoAssembler() {
        throw new UnsupportedOperationException(UTILITY_CLASS_INSTANTIATION_MESSAGE);
    }

    /**
     * 报告聚合根转视图对象
     *
     * @param report   报告聚合根
     * @param taskName 任务名称，可为 null
     * @return 报告视图对象
     */
    public static TestReportVO toVO(TestReport report, String taskName) {
        return BeanCopyUtils.copy(report, TestReportVO.class, (source, target) -> {
            target.setTaskName(taskName);
            target.setPassedCount(source.getPassCount());
            target.setFailedCount(source.getFailCount());
            target.setSkippedCount(source.getSkipCount());
        });
    }

    /**
     * 失败用例快照转视图对象
     *
     * @param snapshot 失败用例快照
     * @return 失败用例视图对象
     */
    public static FailedCaseVO toVO(FailedCaseSnapshot snapshot) {
        return toVO(snapshot, null, null, null, null);
    }

    /**
     * 失败用例快照与质量域补充信息转视图对象
     *
     * @param snapshot     失败用例快照
     * @param manualReason 手动标记的失败原因
     * @param manualRemark 手动标记的补充说明
     * @param aiRootCause  AI 分析可能原因
     * @param aiConfidence AI 置信度
     * @return 失败用例视图对象
     */
    public static FailedCaseVO toVO(FailedCaseSnapshot snapshot, String manualReason, String manualRemark,
                                    String aiRootCause, Integer aiConfidence) {
        return BeanCopyUtils.copy(snapshot, FailedCaseVO.class, (source, target) -> {
            target.setManualReason(manualReason);
            target.setManualRemark(manualRemark);
            target.setAiRootCause(aiRootCause);
            target.setAiConfidence(aiConfidence);
        });
    }

    /**
     * 缺陷聚合根转视图对象
     *
     * @param defect 缺陷聚合根
     * @param caseNo 关联用例编号，可为 null
     * @return 缺陷视图对象
     */
    public static DefectVO toVO(DefectRecord defect, String caseNo) {
        return BeanCopyUtils.copy(defect, DefectVO.class,
                (source, target) -> target.setCaseNo(caseNo));
    }

    /**
     * 日统计聚合根转视图对象
     *
     * @param stats 日统计聚合根
     * @return 质量趋势视图对象
     */
    public static QualityTrendVO toVO(QualityDailyStats stats) {
        return BeanCopyUtils.copy(stats, QualityTrendVO.class);
    }
}
