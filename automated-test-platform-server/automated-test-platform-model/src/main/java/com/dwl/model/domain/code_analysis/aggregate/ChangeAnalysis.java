package com.dwl.model.domain.code_analysis.aggregate;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.dwl.common.ddd.AggregateRoot;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.enums.SelectedStatus;
import com.dwl.common.enums.SourceType;
import com.dwl.common.enums.code_analysis.AiSummaryStatus;
import com.dwl.common.enums.code_analysis.CaseGenerationStatus;
import com.dwl.common.enums.code_analysis.ChangeAnalysisStatus;
import com.dwl.common.enums.code_analysis.RiskLevel;
import com.dwl.common.exception.code_analysis.CodeAnalysisException;
import com.dwl.model.domain.code_analysis.entity.AffectedScope;
import com.dwl.model.domain.code_analysis.entity.ChangeAnalysisCommit;
import com.dwl.model.domain.code_analysis.valueobject.ChangeScale;
import com.dwl.model.domain.code_analysis.valueobject.DiffPatch;
import com.dwl.model.domain.code_analysis.valueobject.RiskAssessment;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.io.Serial;
import java.util.*;

import static com.dwl.common.constant.code_analysis.CodeAnalysisConstant.INVALID_RISK_LEVEL_MESSAGE_PREFIX;

/**
 * 变更分析聚合根
 * <p>
 * 代码分析域的核心聚合根，封装代码变更分析的业务规则
 * <p>
 * 包含：分析编号、仓库 ID、分支、提交范围、风险等级、AI 分析结果、影响范围、关联提交
 *
 * @Author ByDWL
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@TableName("change_analysis")
@Schema(description = """
        变更分析聚合根
        
        代码分析域的核心聚合根，封装代码变更分析的业务规则
        
        包含：分析编号、仓库 ID、分支、提交范围、风险等级、AI 分析结果、影响范围、关联提交
        """)
public class ChangeAnalysis extends AggregateRoot<Long> {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 分析编号
     */
    @Schema(description = "分析编号",
            example = "CA-20260101-0001")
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
     * 起始提交哈希
     */
    @Schema(description = "起始 Commit Hash")
    private String startCommitHash;

    /**
     * 截止提交哈希
     */
    @Schema(description = "截止 Commit Hash")
    private String endCommitHash;

    /**
     * 变更文件数
     */
    @Schema(description = "变更文件数，null 表示规模未知",
            example = "12")
    private Integer changedFiles;

    /**
     * 新增行数
     */
    @Schema(description = "新增行数，null 表示规模未知",
            example = "820")
    private Integer additions;

    /**
     * 删除行数
     */
    @Schema(description = "删除行数，null 表示规模未知",
            example = "340")
    private Integer deletions;

    /**
     * 补丁文本（可为空）
     */
    @Schema(description = "引擎返回的补丁文本，落库前已做敏感信息脱敏，旧分析为空")
    @TableField(updateStrategy = FieldStrategy.NEVER)
    private String diffPatch;

    /**
     * 补丁是否被截断：0-否 1-是
     */
    @Schema(description = "补丁是否被截断：0-否 1-是",
            example = "0")
    @TableField(updateStrategy = FieldStrategy.NEVER)
    private Integer diffPatchTruncated;

    /**
     * 变更文件路径列表 JSON，供 AI 与影响关系图使用
     */
    @Schema(description = "变更文件路径列表 JSON，供 AI 与影响关系图使用")
    private String changedFileList;

    /**
     * 触发来源
     */
    @Schema(description = "触发来源",
            example = "auto",
            implementation = SourceType.class)
    private String triggerSource;

    /**
     * 手动触发用户 ID
     */
    @Schema(description = "手动触发用户 ID")
    private Long triggerUserId;

    /**
     * 风险等级
     */
    @Schema(description = "AI 风险等级",
            example = "low",
            implementation = RiskLevel.class)
    private String riskLevel;

    /**
     * 手动调整后的风险等级
     */
    @Schema(description = "手动调整风险等级",
            example = "low",
            implementation = RiskLevel.class)
    private String riskLevelManual;

    /**
     * 风险等级调整原因
     */
    @Schema(description = "风险等级调整原因")
    private String riskAdjustReason;

    /**
     * 风险分数（0-100）
     */
    @Schema(description = "风险分数 0-100，写入时计算一次，null 表示历史数据未评分",
            example = "78")
    private Integer riskScore;

    /**
     * 风险因素明细 JSON，与风险分数同时写入
     */
    @Schema(description = "风险因素明细 JSON，与风险分数同时写入")
    private String riskFactors;

    /**
     * AI 变更摘要
     */
    @Schema(description = "AI 变更摘要")
    @TableField(updateStrategy = FieldStrategy.NEVER)
    private String aiSummary;

    /**
     * AI 测试建议
     */
    @Schema(description = "AI 测试建议")
    @TableField(updateStrategy = FieldStrategy.NEVER)
    private String aiTestSuggestion;

    /**
     * AI 变更摘要状态：pending/generated/unavailable
     */
    @Schema(description = "AI 变更摘要状态：pending/generated/unavailable",
            example = "pending",
            implementation = AiSummaryStatus.class)
    @TableField(updateStrategy = FieldStrategy.NEVER)
    private String aiSummaryStatus;

    /**
     * AI 变更摘要不可用原因，仅在状态为 unavailable 时有值
     */
    @Schema(description = "AI 变更摘要不可用原因，仅在状态为 unavailable 时有值")
    @TableField(updateStrategy = FieldStrategy.NEVER)
    private String aiSummaryError;

    /**
     * AI 变更摘要来源：llm-真实模型 heuristic-服务内启发式，为空表示历史数据未记录
     */
    @Schema(description = "AI 变更摘要来源：llm-真实模型 heuristic-服务内启发式，为空表示历史数据未记录",
            example = "llm")
    @TableField(updateStrategy = FieldStrategy.NEVER)
    private String aiSummarySource;

    /**
     * 手动补充说明
     */
    @Schema(description = "手动补充变更说明")
    private String manualDescription;

    /**
     * 失败原因
     */
    @Schema(description = "失败原因，仅在状态为 failed 时有值")
    private String failureReason;

    /**
     * AI 用例生成状态：pending/generating/generated/skipped/failed
     */
    @Schema(description = "AI 用例生成状态：pending/generating/generated/skipped/failed",
            example = "pending",
            implementation = CaseGenerationStatus.class)
    private String caseGenerationStatus;

    /**
     * AI 用例生成失败或部分失败原因
     */
    @Schema(description = "AI 用例生成失败或部分失败原因，仅生成失败或部分页面失败时有值")
    private String caseGenerationError;

    /**
     * 状态
     */
    @Schema(description = "状态",
            example = "completed",
            implementation = ChangeAnalysisStatus.class)
    private String status;

    /**
     * 影响范围列表
     */
    @Schema(description = "影响范围列表")
    @Builder.Default
    private transient List<AffectedScope> affectedScopes = new ArrayList<>();

    /**
     * 关联提交列表
     */
    @Schema(description = "关联提交列表")
    @Builder.Default
    private transient List<ChangeAnalysisCommit> analysisCommits = new ArrayList<>();

    /* ================================================================
     * 业务方法
     * ================================================================ */

    /**
     * 工厂方法：创建变更分析
     *
     * @param analysisNo      分析编号
     * @param repoId          仓库 ID
     * @param branch          分支名
     * @param startCommitHash 起始提交哈希
     * @param endCommitHash   截止提交哈希
     * @param triggerSource   触发来源
     * @param triggerUserId   手动触发用户 ID
     * @return 新变更分析
     */
    public static ChangeAnalysis create(String analysisNo, Long repoId, String branch,
                                        String startCommitHash, String endCommitHash,
                                        String triggerSource, Long triggerUserId) {
        return ChangeAnalysis.builder()
                .analysisNo(analysisNo)
                .repoId(repoId)
                .branch(branch)
                .startCommitHash(startCommitHash)
                .endCommitHash(endCommitHash)
                .triggerSource(triggerSource)
                .triggerUserId(triggerUserId)
                .status(ChangeAnalysisStatus.PENDING.getCode())
                .aiSummaryStatus(AiSummaryStatus.PENDING.getCode())
                .affectedScopes(new ArrayList<>())
                .analysisCommits(new ArrayList<>())
                .build();
    }

    /**
     * 开始分析
     */
    public void startAnalysis() {
        if (!ChangeAnalysisStatus.PENDING.getCode().equals(this.status)) {
            throw CodeAnalysisException.analysisStatusError(this.status, ChangeAnalysisStatus.PENDING.getCode());
        }
        this.status = ChangeAnalysisStatus.RUNNING.getCode();
    }

    /**
     * 完成分析
     *
     * @param riskLevel        风险等级
     * @param aiSummary        AI 变更摘要
     * @param aiTestSuggestion AI 测试建议
     */
    public void completeAnalysis(String riskLevel, String aiSummary, String aiTestSuggestion) {
        if (!ChangeAnalysisStatus.RUNNING.getCode().equals(this.status)) {
            throw CodeAnalysisException.analysisStatusError(this.status, ChangeAnalysisStatus.RUNNING.getCode());
        }
        this.riskLevel = riskLevel;
        this.aiSummary = aiSummary;
        this.aiTestSuggestion = aiTestSuggestion;
        this.status = ChangeAnalysisStatus.COMPLETED.getCode();
    }

    /**
     * 分析失败
     * <p>
     * 引擎明确返回业务失败时由应用层调用，落失败状态与原因；
     * 失败原因只允许在运行中写入一次
     *
     * @param failureReason 失败原因
     */
    public void failAnalysis(String failureReason) {
        if (!ChangeAnalysisStatus.RUNNING.getCode().equals(this.status)) {
            throw CodeAnalysisException.analysisStatusError(this.status, ChangeAnalysisStatus.RUNNING.getCode());
        }
        this.status = ChangeAnalysisStatus.FAILED.getCode();
        this.failureReason = (Objects.isNull(failureReason) || failureReason.isBlank())
                ? null : failureReason;
    }

    /**
     * 是否已生成 AI 变更摘要
     * <p>
     * 供异步补齐做幂等判定，已生成时不再重复调用 AI
     *
     * @return 已生成返回 true
     */
    public boolean isAiSummaryGenerated() {
        return AiSummaryStatus.GENERATED.getCode().equals(this.aiSummaryStatus);
    }

    /**
     * 人工调整风险等级
     *
     * @param riskLevelManual 手动调整后的风险等级
     * @param reason          调整原因
     */
    public void adjustRiskLevel(String riskLevelManual, String reason) {
        if (!RiskLevel.exists(riskLevelManual)) {
            throw new CodeAnalysisException(ErrorCode.BAD_REQUEST, INVALID_RISK_LEVEL_MESSAGE_PREFIX + riskLevelManual);
        }
        this.riskLevelManual = riskLevelManual;
        this.riskAdjustReason = reason;
    }

    /**
     * 记录变更规模
     * <p>
     * 由应用层在写入分析时调用一次并落库，查询侧直接读取，不在查询时重复派生
     *
     * @param scale 变更规模值对象
     */
    public void recordChangeScale(ChangeScale scale) {
        this.changedFiles = scale.changedFiles();
        this.additions = scale.additions();
        this.deletions = scale.deletions();
    }

    /**
     * 记录引擎补丁文本
     * <p>
     * 补丁在创建分析时写入一次，之后不允许更新；空白补丁按 NULL 落库，
     * 摘要侧据此走空 diff 降级路径
     *
     * @param patch 已脱敏的补丁值对象
     */
    public void recordDiffPatch(DiffPatch patch) {
        this.diffPatch = patch.content();
        this.diffPatchTruncated = patch.truncatedFlag();
    }

    /**
     * 记录变更文件列表
     * <p>
     * 创建分析时写入一次，空白内容按 NULL 落库，影响关系图读取该列表构建文件节点
     *
     * @param changedFileList 变更文件路径列表 JSON
     */
    public void recordChangedFileList(String changedFileList) {
        this.changedFileList = (Objects.isNull(changedFileList) || changedFileList.isBlank())
                ? null : changedFileList;
    }

    /**
     * 记录手动补充说明
     * <p>
     * 创建分析时写入一次；去除首尾空白，空白输入归一为 NULL，避免空串污染展示
     *
     * @param manualDescription 手动补充说明
     */
    public void recordManualDescription(String manualDescription) {
        this.manualDescription = (Objects.isNull(manualDescription) || manualDescription.isBlank())
                ? null : manualDescription.trim();
    }

    /**
     * 写入风险评估结果
     * <p>
     * 风险分数与风险因素必须成对写入，保证同一份分析在任何入口读到的分数一致
     *
     * @param assessment 风险评估值对象
     */
    public void applyRiskAssessment(RiskAssessment assessment) {
        this.riskScore = Math.clamp(assessment.score(), 0, 100);
        this.riskFactors = assessment.factorsJson();
    }

    /**
     * 添加影响范围
     *
     * @param scopeType  范围类型
     * @param scopeName  范围名称
     * @param scopePath  范围路径或标识
     * @param impactKind 影响类型
     * @param evidence   影响依据
     */
    public void addAffectedScope(String scopeType, String scopeName, String scopePath,
                                 String impactKind, String evidence) {
        addAffectedScope(scopeType, scopeName, scopePath, impactKind, evidence, null);
    }

    /**
     * 添加影响范围（含文件变更类型）
     *
     * @param scopeType  范围类型
     * @param scopeName  范围名称
     * @param scopePath  范围路径或标识
     * @param impactKind 影响类型
     * @param evidence   影响依据
     * @param changeType 文件变更类型
     */
    public void addAffectedScope(String scopeType, String scopeName, String scopePath,
                                 String impactKind, String evidence, String changeType) {
        addAffectedScope(scopeType, scopeName, scopePath, impactKind, evidence, changeType, null);
    }

    /**
     * 添加影响范围（含关联文件）
     *
     * @param scopeType    范围类型
     * @param scopeName    范围名称
     * @param scopePath    范围路径或标识
     * @param impactKind   影响类型
     * @param evidence     影响依据
     * @param changeType   文件变更类型
     * @param relatedFiles 关联文件路径列表 JSON
     */
    public void addAffectedScope(String scopeType, String scopeName, String scopePath,
                                 String impactKind, String evidence, String changeType,
                                 String relatedFiles) {
        this.affectedScopes.add(
                AffectedScope.create(this.id, scopeType, scopeName, scopePath,
                        impactKind, evidence, changeType, relatedFiles));
    }

    /**
     * 统计真实影响范围数量（排除符号级条目）
     * <p>
     * 风险评分只应反映真实的文件级/接口级影响范围，符号条目仅用于追溯。
     *
     * @return 真实影响范围数量
     */
    public int countRealAffectedScopes() {
        return (int) this.affectedScopes.stream().filter(scope -> !scope.isSymbolScope()).count();
    }

    /**
     * 选入/取消回归范围
     *
     * @param scopeId  影响范围 ID
     * @param selected 是否选入
     */
    public void toggleRegression(Long scopeId, boolean selected) {
        this.affectedScopes.stream()
                .filter(s -> scopeId.equals(s.getId()))
                .findFirst()
                .ifPresent(s -> s.setSelectedForRegression(selected ? SelectedStatus.SELECTED.getValue() : SelectedStatus.NOT_SELECTED.getValue()));
    }

    /**
     * 批量人工覆盖圈选结果
     *
     * @param selections 范围 ID 与目标入选状态的映射
     * @param reason     调整原因
     * @param userId     操作人 ID
     */
    public void applyScopeSelection(Map<Long, Boolean> selections, String reason, Long userId) {
        if (Objects.isNull(selections) || selections.isEmpty()) {
            return;
        }
        for (Map.Entry<Long, Boolean> entry : selections.entrySet()) {
            requireScope(entry.getKey())
                    .applyManualSelection(Boolean.TRUE.equals(entry.getValue()), reason, userId);
        }
    }

    /**
     * 人工新增影响范围
     *
     * @param scopeType 范围类型
     * @param scopeName 范围名称
     * @param scopePath 范围路径或标识
     * @param reason    新增原因
     * @param userId    操作人 ID
     * @return 新增的影响范围
     */
    public AffectedScope addManualScope(String scopeType, String scopeName, String scopePath,
                                        String reason, Long userId) {
        AffectedScope scope = AffectedScope.createManual(this.id, scopeType, scopeName, scopePath,
                reason, userId);
        this.affectedScopes.add(scope);
        return scope;
    }

    /**
     * 删除人工新增的影响范围
     * <p>
     * 自动条目不允许删除，只能取消入选并记录原因
     *
     * @param scopeId 影响范围 ID
     * @return 被删除的影响范围
     */
    public AffectedScope removeManualScope(Long scopeId) {
        AffectedScope scope = requireScope(scopeId);
        if (!scope.isManuallyAdded()) {
            throw new CodeAnalysisException(ErrorCode.AFFECTED_SCOPE_NOT_MANUAL,
                    "仅人工新增的影响范围允许删除：" + scopeId);
        }
        this.affectedScopes.remove(scope);
        return scope;
    }

    /**
     * 恢复自动圈选结论
     *
     * @param scopeId 影响范围 ID
     */
    public void resetScopeSelection(Long scopeId) {
        AffectedScope scope = requireScope(scopeId);
        if (!scope.resetToAuto()) {
            throw new CodeAnalysisException(ErrorCode.AFFECTED_SCOPE_NOT_MANUAL,
                    "人工新增条目不支持恢复自动：" + scopeId);
        }
    }

    /**
     * 按 ID 查找聚合内影响范围
     *
     * @param scopeId 影响范围 ID
     * @return 影响范围
     */
    private AffectedScope requireScope(Long scopeId) {
        return this.affectedScopes.stream()
                .filter(scope -> Objects.nonNull(scopeId) && scopeId.equals(scope.getId()))
                .findFirst()
                .orElseThrow(() -> new CodeAnalysisException(ErrorCode.AFFECTED_SCOPE_NOT_FOUND,
                        "影响范围不存在：" + scopeId));
    }

    /**
     * 关联提交
     *
     * @param commitId 提交记录 ID
     */
    public void associateCommit(Long commitId) {
        this.analysisCommits.add(ChangeAnalysisCommit.create(this.id, commitId));
    }

    /**
     * 获取影响范围列表
     *
     * @return 不可变影响范围列表
     */
    public List<AffectedScope> getAffectedScopes() {
        return Collections.unmodifiableList(this.affectedScopes);
    }

    /**
     * 获取关联提交列表
     *
     * @return 不可变关联提交列表
     */
    public List<ChangeAnalysisCommit> getAnalysisCommits() {
        return Collections.unmodifiableList(this.analysisCommits);
    }

}