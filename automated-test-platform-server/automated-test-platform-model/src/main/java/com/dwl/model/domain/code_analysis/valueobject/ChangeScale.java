package com.dwl.model.domain.code_analysis.valueobject;

import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;

/**
 * 变更规模值对象
 * <p>
 * 统一承载变更文件数、新增行数与删除行数，负责非负归一与规模未知判定，
 * 避免调用方各自处理 null 与负数口径
 *
 * @param changedFiles 变更文件数
 * @param additions    新增行数
 * @param deletions    删除行数
 * @Author ByDWL
 */
@Schema(description = """
        变更规模值对象
        
        统一承载变更文件数、新增行数与删除行数，负责非负归一与规模未知判定，避免调用方各自处理 null 与负数口径
        """)
public record ChangeScale(
        @Schema(description = "变更文件数") int changedFiles,
        @Schema(description = "新增行数") int additions,
        @Schema(description = "删除行数") int deletions
) implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 创建变更规模值对象
     * <p>
     * null 按 0 处理，负数归一为 0
     *
     * @param changedFiles 变更文件数
     * @param additions    新增行数
     * @param deletions    删除行数
     * @return 变更规模值对象
     */
    public static ChangeScale of(Integer changedFiles, Integer additions, Integer deletions) {
        return new ChangeScale(nonNegative(changedFiles), nonNegative(additions), nonNegative(deletions));
    }

    /**
     * 非负整型归一，null 按 0 处理
     *
     * @param value 原始值
     * @return 非负整型值
     */
    private static int nonNegative(Integer value) {
        return Objects.isNull(value) ? 0 : Math.max(value, 0);
    }

    /**
     * 判断变更规模是否已知
     * <p>
     * 三项均为 0 视为未知，风险评分不计规模分与改动量分
     *
     * @return 是否已知
     */
    public boolean isKnown() {
        return changedFiles > 0 || additions > 0 || deletions > 0;
    }

    /**
     * 计算变更行数
     *
     * @return 新增行数与删除行数之和
     */
    public int changedLines() {
        return additions + deletions;
    }
}
