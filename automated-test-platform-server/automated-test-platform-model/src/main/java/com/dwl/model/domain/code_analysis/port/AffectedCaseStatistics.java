package com.dwl.model.domain.code_analysis.port;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 受影响用例统计
 * <p>
 * 代码分析域读模型，表示某个分析下受影响用例的计数
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        受影响用例统计
        
        代码分析域读模型，表示某个分析下受影响用例的计数
        """)
public class AffectedCaseStatistics implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 受影响用例总数
     */
    @Schema(description = "受影响用例总数")
    @Builder.Default
    private int total = 0;

    /**
     * 待处理数量
     */
    @Schema(description = "待处理数量")
    @Builder.Default
    private int pending = 0;

    /**
     * 需更新数量
     */
    @Schema(description = "需更新数量")
    @Builder.Default
    private int needUpdate = 0;

    /**
     * 需新增数量
     */
    @Schema(description = "需新增数量")
    @Builder.Default
    private int needNew = 0;
}