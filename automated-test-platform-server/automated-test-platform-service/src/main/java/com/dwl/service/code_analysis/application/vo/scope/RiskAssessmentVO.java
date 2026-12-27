package com.dwl.service.code_analysis.application.vo.scope;

import com.dwl.common.enums.SourceType;
import com.dwl.common.enums.code_analysis.ChangeAnalysisStatus;
import com.dwl.common.enums.code_analysis.RiskLevel;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 风险评估视图对象
 * <p>
 * 风险分数与风险因素在写入侧计算并落库，查询侧直接读取；
 * 历史数据 risk_score 为 NULL 时 riskScoreKnown 为 false
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        风险评估视图对象
        
        风险分数与风险因素在写入侧计算并落库，查询侧直接读取；
        历史数据 risk_score 为 NULL 时 riskScoreKnown 为 false
        """)
public class RiskAssessmentVO implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 分析 ID
     */
    @Schema(description = "分析 ID",
            example = "1")
    private Long analysisId;

    /**
     * 分析编号
     */
    @Schema(description = "分析编号",
            example = "CA-20261113-0001")
    private String analysisNo;

    /**
     * 仓库 ID
     */
    @Schema(description = "仓库 ID",
            example = "1")
    private Long repoId;

    /**
     * 分支名
     */
    @Schema(description = "分支名",
            example = "main")
    private String branch;

    /**
     * 触发来源
     */
    @Schema(description = "触发来源",
            example = "auto",
            implementation = SourceType.class)
    private String triggerSource;

    /**
     * 分析状态
     */
    @Schema(description = "分析状态",
            example = "completed",
            implementation = ChangeAnalysisStatus.class)
    private String status;

    /**
     * AI 风险等级
     */
    @Schema(description = "AI 风险等级",
            example = "high",
            implementation = RiskLevel.class)
    private String riskLevel;

    /**
     * 手动调整风险等级
     */
    @Schema(description = "手动调整风险等级",
            example = "medium",
            implementation = RiskLevel.class)
    private String riskLevelManual;

    /**
     * 生效风险等级 (人工调整优先)
     */
    @Schema(description = "生效风险等级 (人工调整优先)",
            example = "medium",
            implementation = RiskLevel.class)
    private String effectiveRiskLevel;

    /**
     * 风险调整原因
     */
    @Schema(description = "风险调整原因")
    private String riskAdjustReason;

    /**
     * 风险分数 (0-100，写入时计算并落库)
     */
    @Schema(description = "风险分数 (0-100，写入时计算并落库)",
            example = "78")
    private Integer riskScore;

    /**
     * 风险分数是否已知，历史数据未评分时为 false
     */
    @Schema(description = "风险分数是否已知，历史数据未评分时为 false",
            example = "true")
    private Boolean riskScoreKnown;

    /**
     * 风险因素列表
     */
    @Schema(description = "风险因素列表")
    private List<RiskFactorVO> riskFactors;

    /**
     * 关联提交数
     */
    @Schema(description = "关联提交数",
            example = "1")
    private Integer commitCount;

    /**
     * 最新提交 Hash
     */
    @Schema(description = "最新提交 Hash",
            example = "a1b2c3d4")
    private String latestCommitHash;

    /**
     * 最新提交信息
     */
    @Schema(description = "最新提交信息")
    private String latestCommitMessage;

    /**
     * 最新提交作者
     */
    @Schema(description = "最新提交作者",
            example = "张三")
    private String latestCommitAuthor;

    /**
     * 最新提交时间
     */
    @Schema(description = "最新提交时间")
    private LocalDateTime latestCommitTime;

    /**
     * 变更文件数
     */
    @Schema(description = "变更文件数",
            example = "12")
    private Integer changedFiles;

    /**
     * 新增行数
     */
    @Schema(description = "新增行数",
            example = "820")
    private Integer additions;

    /**
     * 删除行数
     */
    @Schema(description = "删除行数",
            example = "340")
    private Integer deletions;

    /**
     * 变更规模是否已知，false 时前端应展示「规模未知」
     */
    @Schema(description = "变更规模是否已知，false 时前端应展示「规模未知」",
            example = "true")
    private Boolean changeScaleKnown;

    /**
     * 影响范围数量
     */
    @Schema(description = "影响范围数量",
            example = "8")
    private Integer affectedScopeCount;

    /**
     * 受影响用例数量
     */
    @Schema(description = "受影响用例数量",
            example = "10")
    private Integer affectedCaseCount;

    /**
     * 待处理用例数量
     */
    @Schema(description = "待处理用例数量",
            example = "5")
    private Integer pendingCaseCount;

    /**
     * 需更新用例数量
     */
    @Schema(description = "需更新用例数量",
            example = "3")
    private Integer needUpdateCount;

    /**
     * 需新增用例数量
     */
    @Schema(description = "需新增用例数量",
            example = "2")
    private Integer needNewCount;

    /**
     * 创建时间
     */
    @Schema(description = "创建时间")
    private LocalDateTime createdAt;
}
