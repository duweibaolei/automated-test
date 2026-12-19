package com.dwl.service.code_analysis.application.assembler;

import com.dwl.common.enums.testmanagement.AffectedType;
import com.dwl.common.enums.testmanagement.AutomationStatus;
import com.dwl.common.enums.testmanagement.HandlingStatus;
import com.dwl.common.enums.testmanagement.RecommendedAction;
import com.dwl.common.util.BeanCopyUtils;
import com.dwl.model.domain.code_analysis.port.AffectedCaseRecord;
import com.dwl.service.code_analysis.application.vo.AffectedCaseVO;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Objects;

/**
 * 受影响用例装配器
 * <p>
 * 将代码分析域读模型映射为受影响用例 VO，并派生自动化状态与推荐动作
 *
 * @Author ByDWL
 */
@Schema(description = """
        受影响用例装配器
        
        将代码分析域读模型映射为受影响用例 VO，并派生自动化状态与推荐动作
        """)
public final class AffectedCaseVoAssembler {

    private AffectedCaseVoAssembler() {
    }

    /**
     * 组装受影响用例 VO
     *
     * @param record 受影响用例记录
     * @return 受影响用例 VO
     */
    public static AffectedCaseVO toAffectedCaseVO(AffectedCaseRecord record) {
        return BeanCopyUtils.copy(record, AffectedCaseVO.class, (source, target) -> {
            target.setAutomationStatus(resolveAutomationStatus(source));
            target.setRecommendedAction(resolveRecommendedAction(source));
        });
    }

    /**
     * 取自动化状态：优先使用用例上的独立列，历史数据为空时按来源兜底
     *
     * @param record 受影响用例记录
     * @return 自动化状态编码
     */
    private static String resolveAutomationStatus(AffectedCaseRecord record) {
        if (Objects.nonNull(record.getAutomationStatus()) && !record.getAutomationStatus().isBlank()) {
            return record.getAutomationStatus();
        }
        return AutomationStatus.fromSource(record.getCaseSource());
    }

    /**
     * 由影响类型与处理状态派生推荐动作
     *
     * @param record 受影响用例记录
     * @return 推荐动作编码
     */
    private static String resolveRecommendedAction(AffectedCaseRecord record) {
        String handlingStatus = record.getHandlingStatus();
        if (HandlingStatus.TESTED.getCode().equals(handlingStatus)
                || HandlingStatus.BYPASSED.getCode().equals(handlingStatus)) {
            return RecommendedAction.NONE.getCode();
        }

        String affectedType = record.getAffectedType();
        if (AffectedType.ADDED.getCode().equals(affectedType)) {
            return RecommendedAction.CREATE_CASE.getCode();
        }
        if (AffectedType.DELETED.getCode().equals(affectedType)) {
            return RecommendedAction.ARCHIVE_CASE.getCode();
        }
        if (AffectedType.MODIFIED.getCode().equals(affectedType)) {
            return RecommendedAction.UPDATE_CASE.getCode();
        }
        if (AffectedType.RISK_AFFECTED.getCode().equals(affectedType)) {
            return RecommendedAction.REVIEW_AND_TEST.getCode();
        }
        return RecommendedAction.NONE.getCode();
    }
}
