package com.dwl.model.domain.code_analysis.policy;

import com.dwl.common.enums.code_analysis.impact.ImpactKind;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Objects;

/**
 * 回归圈选策略
 * <p>
 * 由引擎返回的影响类型（impact_kind）推导影响范围是否默认纳入回归，
 * 并给出可读的入选/未入选原因。写入侧用它生成 selected_for_regression 初值，
 * 查询侧用同一份规则解释持久化结果，避免两处口径分叉。
 *
 * @Author ByDWL
 */
@Schema(description = """
        回归圈选策略
        
        由引擎返回的影响类型（impact_kind）推导影响范围是否默认纳入回归，
        并给出可读的入选/未入选原因。写入侧用它生成 selected_for_regression 初值，
        查询侧用同一份规则解释持久化结果，避免两处口径分叉。
        """)
public final class RegressionSelectionPolicy {

    private RegressionSelectionPolicy() {
    }

    /**
     * 判断影响类型是否默认纳入回归
     * <p>
     * 只有符号级条目不入选；变更文件、依赖闭包与未知类型均按保守策略入选，
     * 避免降级分析或旧引擎缺少影响类型时静默丢失回归覆盖。
     *
     * @param impactKind 影响类型
     * @return true 表示默认入选
     */
    public static boolean selectedByDefault(String impactKind) {
        if (Objects.isNull(impactKind)) {
            return true;
        }
        ImpactKind kind = ImpactKind.fromCode(impactKind);
        if (Objects.isNull(kind)) {
            return true;
        }
        return switch (kind) {
            case SYMBOL, CHANGED_SYMBOL -> false;
            default -> true;
        };
    }

    /**
     * 解释入选或未入选的原因
     * <p>
     * 标记与规则一致时表述为自动结论；不一致时保持中性，不臆断为人工操作，
     * 统一提示「可能为人工调整或历史数据」。
     *
     * @param impactKind 影响类型
     * @param selected   是否选入
     * @return 可读原因
     */
    public static String explain(String impactKind, boolean selected) {
        boolean defaultSelected = selectedByDefault(impactKind);
        String reason = defaultReason(impactKind);
        if (defaultSelected == selected) {
            return (selected ? "自动入选：" : "未自动入选：") + reason;
        }
        return (selected ? "已入选：" : "未入选：") + reason
                + "；当前标记与规则不一致，可能为人工调整或历史数据";
    }

    /**
     * 影响类型对应的规则理由
     *
     * @param impactKind 影响类型
     * @return 规则理由
     */
    private static String defaultReason(String impactKind) {
        if (Objects.isNull(impactKind)) {
            return "影响类型缺失，按保守策略纳入回归，需人工确认";
        }
        ImpactKind kind = ImpactKind.fromCode(impactKind);
        if (Objects.isNull(kind)) {
            return "影响类型未知，按保守策略纳入回归，需人工确认";
        }
        return switch (kind) {
            case CHANGED_FILE -> "变更文件本身，必须纳入回归";
            case DIRECT_DEPENDENT -> "直接依赖变更文件，一跳波及";
            case TRANSITIVE_DEPENDENT -> "传递依赖变更文件，处于影响闭包内（深度 ≤ 3）";
            case SYMBOL -> "符号级追溯条目，所属变更文件已单独入选";
            case CHANGED_SYMBOL -> "改动命中的符号属于追溯条目，随所属变更文件回归";
            default -> "影响类型未知，按保守策略纳入回归，需人工确认";
        };
    }
}