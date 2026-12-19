package com.dwl.model.domain.code_analysis.policy;

import com.dwl.common.enums.code_analysis.RiskLevel;
import com.dwl.model.domain.code_analysis.valueobject.ChangeScale;

/**
 * 变更风险评定策略
 * <p>
 * 按变更规模推导风险等级、变更摘要与测试建议，供本地启发式分析与引擎分析共用，
 * 避免引擎可用时再回头调用降级实现补算风险
 *
 * @Author ByDWL
 */
public final class RiskAssessmentPolicy {

    /**
     * 高风险变更行数阈值
     */
    private static final int HIGH_CHANGED_LINES = 300;

    /**
     * 高风险变更文件数阈值
     */
    private static final int HIGH_CHANGED_FILES = 10;

    /**
     * 中风险变更行数阈值
     */
    private static final int MEDIUM_CHANGED_LINES = 100;

    /**
     * 中风险变更文件数阈值
     */
    private static final int MEDIUM_CHANGED_FILES = 5;

    private RiskAssessmentPolicy() {
    }

    /**
     * 按变更规模判定风险等级
     *
     * @param changedFiles 变更文件数
     * @param additions    新增行数
     * @param deletions    删除行数
     * @return 风险等级
     */
    public static RiskLevel assess(Integer changedFiles, Integer additions, Integer deletions) {
        return assess(ChangeScale.of(changedFiles, additions, deletions));
    }

    /**
     * 按变更规模值对象判定风险等级
     *
     * @param scale 变更规模
     * @return 风险等级
     */
    public static RiskLevel assess(ChangeScale scale) {
        if (scale.changedLines() > HIGH_CHANGED_LINES || scale.changedFiles() > HIGH_CHANGED_FILES) {
            return RiskLevel.HIGH;
        }
        if (scale.changedLines() > MEDIUM_CHANGED_LINES || scale.changedFiles() > MEDIUM_CHANGED_FILES) {
            return RiskLevel.MEDIUM;
        }
        return RiskLevel.LOW;
    }

    /**
     * 生成变更摘要
     *
     * @param changedFiles 变更文件数
     * @param additions    新增行数
     * @param deletions    删除行数
     * @return 变更摘要
     */
    public static String summary(Integer changedFiles, Integer additions, Integer deletions) {
        return summary(ChangeScale.of(changedFiles, additions, deletions));
    }

    /**
     * 按变更规模值对象生成变更摘要
     *
     * @param scale 变更规模
     * @return 变更摘要
     */
    public static String summary(ChangeScale scale) {
        return "本次变更涉及 " + scale.changedFiles() + " 个文件，新增 "
                + scale.additions() + " 行，删除 " + scale.deletions() + " 行。";
    }

    /**
     * 按风险等级给出测试建议
     *
     * @param riskLevel 风险等级
     * @return 测试建议
     */
    public static String suggestion(RiskLevel riskLevel) {
        if (riskLevel == RiskLevel.HIGH) {
            return "建议对受影响接口与页面执行完整回归，并补充边界用例。";
        }
        if (riskLevel == RiskLevel.MEDIUM) {
            return "建议执行受影响模块的主流程回归，重点关注接口契约变化。";
        }
        return "建议执行冒烟用例，确认核心链路未受影响。";
    }
}
