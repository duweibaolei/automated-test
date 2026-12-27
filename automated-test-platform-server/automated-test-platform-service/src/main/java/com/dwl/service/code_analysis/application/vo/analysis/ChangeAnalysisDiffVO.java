package com.dwl.service.code_analysis.application.vo.analysis;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 变更分析差异视图对象
 * <p>
 * 返回落库的脱敏补丁文本与是否截断，供 Agent 只读工具与详情展示复用
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        变更分析差异视图对象
        
        返回落库的脱敏补丁文本与是否截断，供 Agent 只读工具与详情展示复用
        """)
public class ChangeAnalysisDiffVO implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 脱敏补丁文本，旧分析可能为空
     */
    @Schema(description = "脱敏补丁文本，旧分析可能为空",
            example = "diff --git a/foo.java b/foo.java\n...")
    private String diff;

    /**
     * 补丁是否在落库前被截断
     */
    @Schema(description = "补丁是否在落库前被截断",
            example = "false")
    private Boolean truncated;
}
