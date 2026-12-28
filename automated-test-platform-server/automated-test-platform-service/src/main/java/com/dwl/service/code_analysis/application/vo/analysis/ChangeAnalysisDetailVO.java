package com.dwl.service.code_analysis.application.vo.analysis;

import com.dwl.service.code_analysis.application.vo.git.GitCommitVO;
import com.dwl.service.code_analysis.application.vo.scope.AffectedScopeVO;
import com.dwl.service.code_analysis.application.vo.scope.RiskFactorVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 变更分析详情视图对象
 * <p>
 * 聚合变更分析主体、影响范围、关联提交与分析结果完整性字段，供前端详情页一次性获取；
 * 变更文件列表、规模、差异补丁截断标记与风险评分依据只在详情返回，列表保持轻量
 *
 * @Author ByDWL
 */
@Data
@Builder
@Schema(description = """
        变更分析详情视图对象
        
        聚合变更分析主体、影响范围、关联提交与分析结果完整性字段，供前端详情页一次性获取；
        变更文件列表、规模、差异补丁截断标记与风险评分依据只在详情返回，列表保持轻量
        """)
public class ChangeAnalysisDetailVO implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 变更分析主体
     */
    @Schema(description = "变更分析主体")
    private ChangeAnalysisVO analysis;

    /**
     * 影响范围列表
     */
    @Schema(description = "影响范围列表")
    private List<AffectedScopeVO> scopes;

    /**
     * 关联提交列表
     */
    @Schema(description = "关联提交列表")
    private List<GitCommitVO> commits;

    /**
     * 变更文件路径列表，由持久化的变更文件 JSON 解析得到
     */
    @Schema(description = "变更文件路径列表，由持久化的变更文件 JSON 解析得到")
    private List<String> changedFilePaths;

    /**
     * 变更文件数
     */
    @Schema(description = "变更文件数")
    private Integer changedFiles;

    /**
     * 新增行数
     */
    @Schema(description = "新增行数")
    private Integer additions;

    /**
     * 删除行数
     */
    @Schema(description = "删除行数")
    private Integer deletions;

    /**
     * 差异补丁是否因超出上限被截断
     */
    @Schema(description = "差异补丁是否因超出上限被截断")
    private Boolean diffTruncated;

    /**
     * 风险分数，历史数据可能为空
     */
    @Schema(description = "风险分数，历史数据可能为空")
    private Integer riskScore;

    /**
     * 风险评分依据，按因素列出贡献分
     */
    @Schema(description = "风险评分依据，按因素列出贡献分")
    private List<RiskFactorVO> riskFactors;
}