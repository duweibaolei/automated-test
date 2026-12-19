package com.dwl.model.domain.quality.aggregate;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.enums.quality.DefectStatus;
import com.dwl.common.exception.BusinessException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 质量域聚合状态冲突测试
 *
 * @Author ByDWL
 */
class QualityAggregateStateTest {

    /**
     * 非草稿报告发布应抛出报告状态冲突业务异常
     */
    @Test
    @DisplayName("非草稿报告发布抛出报告状态冲突业务异常")
    void shouldRejectPublishWhenReportNotDraft() {
        TestReport report = TestReport.builder()
                .status("published")
                .build();

        BusinessException exception = assertThrows(BusinessException.class, report::publish);

        assertEquals(ErrorCode.REPORT_STATUS_CONFLICT, exception.getErrorCode());
    }

    /**
     * 非打开缺陷解决应抛出缺陷状态冲突业务异常
     */
    @Test
    @DisplayName("非打开缺陷解决抛出缺陷状态冲突业务异常")
    void shouldRejectResolveWhenDefectNotOpen() {
        DefectRecord defect = DefectRecord.builder()
                .status(DefectStatus.CLOSED.getCode())
                .build();

        BusinessException exception = assertThrows(BusinessException.class, () -> defect.resolve(1L));

        assertEquals(ErrorCode.DEFECT_STATUS_CONFLICT, exception.getErrorCode());
    }

    /**
     * 非已解决缺陷关闭应抛出缺陷状态冲突业务异常
     */
    @Test
    @DisplayName("非已解决缺陷关闭抛出缺陷状态冲突业务异常")
    void shouldRejectCloseWhenDefectNotResolved() {
        DefectRecord defect = DefectRecord.builder()
                .status(DefectStatus.OPEN.getCode())
                .build();

        BusinessException exception = assertThrows(BusinessException.class, defect::close);

        assertEquals(ErrorCode.DEFECT_STATUS_CONFLICT, exception.getErrorCode());
    }
}
