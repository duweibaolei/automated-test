package com.dwl.service.code_analysis.application.vo.analysis;

import com.dwl.common.dynamic.DynamicFieldSource;
import com.dwl.common.vo.BaseVO;
import com.dwl.model.domain.code_analysis.aggregate.ChangeAnalysis;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.io.Serial;

/**
 * 变更分析视图对象
 * <p>
 * 应用层出参，不暴露领域对象；字段语义与 change_analysis 表一致。
 * 变更规模、差异补丁、变更文件 JSON 与风险评分依据体量较大或需解析，不进入列表主体，
 * 由详情 VO 的完整性字段与差异、风险评估查询单独承接
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@DynamicFieldSource(value = ChangeAnalysis.class, includeSuperclass = false,
        exclude = {"changedFiles", "additions", "deletions", "diffPatch", "diffPatchTruncated",
                "changedFileList", "riskScore", "riskFactors"})
@Schema(description = """
        变更分析视图对象
        
        应用层出参，不暴露领域对象；字段语义与 change_analysis 表一致
        """)
public class ChangeAnalysisVO extends BaseVO {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 仓库名称
     */
    @Schema(description = "仓库名称",
            example = "automated-test-platform")
    private String repoName;

    /**
     * 关联提交数量
     */
    @Schema(description = "关联提交数量",
            example = "3")
    private Integer commitCount;

    /**
     * 影响范围数量，不含符号级条目
     */
    @Schema(description = "影响范围数量，不含符号级条目",
            example = "12")
    private Integer affectedScopeCount;
}
