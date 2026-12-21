package com.dwl.model.domain.code_analysis.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.dwl.common.ddd.Entity;
import com.dwl.common.enums.ScopePathType;
import com.dwl.common.enums.SelectedStatus;
import com.dwl.common.enums.code_analysis.CodeAnalysisScopeType;
import com.dwl.common.enums.code_analysis.FileChangeType;
import com.dwl.common.enums.code_analysis.impact.ImpactKind;
import com.dwl.common.enums.code_analysis.impact.SelectionSource;
import com.dwl.model.domain.code_analysis.policy.RegressionSelectionPolicy;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.io.Serial;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * 影响范围实体
 * <p>
 * ChangeAnalysis 聚合根内的实体，表示变更分析识别出的影响范围
 * 外部不能直接操作此实体，必须通过 ChangeAnalysis 聚合根的方法
 *
 * @Author ByDWL
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@TableName("affected_scope")
@Schema(description = """
        影响范围实体
        
        ChangeAnalysis 聚合根内的实体，表示变更分析识别出的影响范围
        外部不能直接操作此实体，必须通过 ChangeAnalysis 聚合根的方法
        """)
public class AffectedScope extends Entity<Long> {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 分析 ID
     */
    @Schema(description = "所属分析 ID",
            example = "1")
    private Long analysisId;

    /**
     * 范围类型
     */
    @Schema(description = "范围类型",
            example = "backend_api",
            implementation = CodeAnalysisScopeType.class)
    private String scopeType;

    /**
     * 范围名称
     */
    @Schema(description = "范围名称",
            example = "用户登录接口")
    private String scopeName;

    /**
     * 范围路径或标识
     */
    @Schema(description = "范围路径/标识",
            example = "/api/auth/login",
            implementation = ScopePathType.class)
    private String scopePath;

    /**
     * 影响类型
     */
    @Schema(description = "影响类型：changed_file/direct_dependent/transitive_dependent/symbol/changed_symbol/unknown",
            example = "direct_dependent")
    private String impactKind;

    /**
     * 影响依据
     */
    @Schema(description = "影响依据",
            example = "UserController.java:3 imports com.demo.service.UserService")
    private String evidence;

    /**
     * 关联文件路径列表 JSON，引擎未返回时为空
     */
    @Schema(description = "关联文件路径列表 JSON，引擎未返回时为空")
    private String relatedFiles;

    /**
     * 文件变更类型
     */
    @Schema(description = "文件变更类型：added/modified/deleted/renamed/unknown",
            example = "modified",
            implementation = FileChangeType.class)
    private String changeType;

    /**
     * 入选标记
     */
    @Schema(description = "是否选入回归范围",
            example = "1",
            implementation = SelectedStatus.class)
    private Integer selectedForRegression;

    /**
     * 条目来源：auto-自动分析 manual-人工新增或覆盖
     */
    @Schema(description = "条目来源：auto-自动分析 manual-人工新增或覆盖",
            example = "auto")
    private String selectionSource;

    /**
     * 自动基线快照，支持恢复自动；人工新增行为空
     */
    @Schema(description = "自动基线快照，支持恢复自动；人工新增行为空",
            example = "1")
    private Integer autoSelectedForRegression;

    /**
     * 人工调整/新增原因
     */
    @Schema(description = "人工调整/新增原因")
    private String manualReason;

    /**
     * 最后人工操作人 ID
     */
    @Schema(description = "最后人工操作人 ID")
    private Long manualUserId;

    /**
     * 最后人工操作时间
     */
    @Schema(description = "最后人工操作时间")
    private LocalDateTime manualAdjustedAt;

    /* ================================================================
     * 业务方法
     * ================================================================ */

    /**
     * 工厂方法：创建影响范围
     *
     * @param analysisId 分析 ID
     * @param scopeType  范围类型
     * @param scopeName  范围名称
     * @param scopePath  范围路径或标识
     * @return 新影响范围
     */
    public static AffectedScope create(Long analysisId, String scopeType, String scopeName, String scopePath) {
        return create(analysisId, scopeType, scopeName, scopePath, null, null, null);
    }

    /**
     * 工厂方法：创建带影响类型与依据的影响范围
     *
     * @param analysisId 分析 ID
     * @param scopeType  范围类型
     * @param scopeName  范围名称
     * @param scopePath  范围路径或标识
     * @param impactKind 影响类型
     * @param evidence   影响依据
     * @return 新影响范围
     */
    public static AffectedScope create(Long analysisId, String scopeType, String scopeName,
                                       String scopePath, String impactKind, String evidence) {
        return create(analysisId, scopeType, scopeName, scopePath, impactKind, evidence, null);
    }

    /**
     * 工厂方法：创建带文件变更类型的影响范围
     *
     * @param analysisId 分析 ID
     * @param scopeType  范围类型
     * @param scopeName  范围名称
     * @param scopePath  范围路径或标识
     * @param impactKind 影响类型
     * @param evidence   影响依据
     * @param changeType 文件变更类型，为空时归一为 unknown
     * @return 新影响范围
     */
    public static AffectedScope create(Long analysisId, String scopeType, String scopeName,
                                       String scopePath, String impactKind, String evidence,
                                       String changeType) {
        return create(analysisId, scopeType, scopeName, scopePath, impactKind, evidence,
                changeType, null);
    }

    /**
     * 工厂方法：创建带关联文件的影响范围
     *
     * @param analysisId   分析 ID
     * @param scopeType    范围类型
     * @param scopeName    范围名称
     * @param scopePath    范围路径或标识
     * @param impactKind   影响类型
     * @param evidence     影响依据
     * @param changeType   文件变更类型，为空时归一为 unknown
     * @param relatedFiles 关联文件路径列表 JSON，可为空
     * @return 新影响范围
     */
    public static AffectedScope create(Long analysisId, String scopeType, String scopeName,
                                       String scopePath, String impactKind, String evidence,
                                       String changeType, String relatedFiles) {
        Integer selected = selectedByDefault(impactKind);
        return AffectedScope.builder()
                .analysisId(analysisId)
                .scopeType(scopeType)
                .scopeName(scopeName)
                .scopePath(scopePath)
                .impactKind(impactKind)
                .evidence(evidence)
                .relatedFiles(relatedFiles)
                .changeType(FileChangeType.normalize(changeType))
                // 入选结论由影响类型推导，不再一律默认选入
                .selectedForRegression(selected)
                // 自动基线在创建时固化，供人工覆盖后恢复
                .selectionSource(SelectionSource.AUTO.getCode())
                .autoSelectedForRegression(selected)
                .build();
    }

    /**
     * 创建人工新增的影响范围
     *
     * @param analysisId 分析 ID
     * @param scopeType  范围类型
     * @param scopeName  范围名称
     * @param scopePath  范围路径或标识
     * @param reason     新增原因
     * @param userId     操作人 ID
     * @return 人工新增的影响范围
     */
    public static AffectedScope createManual(Long analysisId, String scopeType, String scopeName,
                                             String scopePath, String reason, Long userId) {
        return AffectedScope.builder()
                .analysisId(analysisId)
                .scopeType(scopeType)
                .scopeName(scopeName)
                .scopePath(scopePath)
                .impactKind(ImpactKind.MANUAL_ADDED.getCode())
                // 原因同时写入依据，保证详情页可直接解释这条人工范围
                .evidence(reason)
                .changeType(FileChangeType.normalize(null))
                .selectedForRegression(SelectedStatus.SELECTED.getValue())
                .selectionSource(SelectionSource.MANUAL.getCode())
                .autoSelectedForRegression(null)
                .manualReason(reason)
                .manualUserId(userId)
                .manualAdjustedAt(LocalDateTime.now())
                .build();
    }

    /**
     * 按影响类型推导默认入选标记
     *
     * @param impactKind 影响类型
     * @return 选入状态值
     */
    private static Integer selectedByDefault(String impactKind) {
        return RegressionSelectionPolicy.selectedByDefault(impactKind)
                ? SelectedStatus.SELECTED.getValue()
                : SelectedStatus.NOT_SELECTED.getValue();
    }

    /**
     * 创建前端页面影响范围
     *
     * @param analysisId 分析 ID
     * @param scopeName  范围名称
     * @param scopePath  范围路径或标识
     * @return 前端页面影响范围
     */
    public static AffectedScope createFrontendPage(Long analysisId, String scopeName, String scopePath) {
        return create(analysisId, CodeAnalysisScopeType.FRONTEND_PAGE.getCode(), scopeName, scopePath);
    }

    /**
     * 创建后端 API 影响范围
     *
     * @param analysisId 分析 ID
     * @param scopeName  范围名称
     * @param scopePath  范围路径或标识
     * @return 后端 API 影响范围
     */
    public static AffectedScope createBackendApi(Long analysisId, String scopeName, String scopePath) {
        return create(analysisId, CodeAnalysisScopeType.BACKEND_API.getCode(), scopeName, scopePath);
    }

    /**
     * 创建数据库表影响范围
     *
     * @param analysisId 分析 ID
     * @param scopeName  范围名称
     * @param scopePath  范围路径或标识
     * @return 数据库表影响范围
     */
    public static AffectedScope createDatabaseTable(Long analysisId, String scopeName, String scopePath) {
        return create(analysisId, CodeAnalysisScopeType.DATABASE_TABLE.getCode(), scopeName, scopePath);
    }

    /**
     * 人工覆盖入选状态
     * <p>
     * 首次覆盖前固化自动基线，之后只更新生效值与人工审计字段
     *
     * @param selected 是否选入
     * @param reason   调整原因
     * @param userId   操作人 ID
     */
    public void applyManualSelection(boolean selected, String reason, Long userId) {
        if (Objects.isNull(this.autoSelectedForRegression)) {
            this.autoSelectedForRegression = this.selectedForRegression;
        }
        this.selectedForRegression = selected
                ? SelectedStatus.SELECTED.getValue() : SelectedStatus.NOT_SELECTED.getValue();
        this.selectionSource = SelectionSource.MANUAL.getCode();
        this.manualReason = reason;
        this.manualUserId = userId;
        this.manualAdjustedAt = LocalDateTime.now();
    }

    /**
     * 恢复自动结论
     * <p>
     * 仅对自动条目有效；人工新增条目不参与恢复，需要删除
     *
     * @return 是否恢复成功
     */
    public boolean resetToAuto() {
        if (Objects.isNull(this.autoSelectedForRegression)) {
            return false;
        }
        this.selectedForRegression = this.autoSelectedForRegression;
        this.selectionSource = SelectionSource.AUTO.getCode();
        this.manualReason = null;
        this.manualUserId = null;
        this.manualAdjustedAt = null;
        return true;
    }

    /**
     * 判断是否为人工新增条目
     *
     * @return 人工新增时返回 true
     */
    public boolean isManuallyAdded() {
        return ImpactKind.MANUAL_ADDED.getCode().equals(this.impactKind);
    }

    /**
     * 判断是否为人工条目
     *
     * @return 人工新增或覆盖时返回 true
     */
    public boolean isManual() {
        return SelectionSource.MANUAL.getCode().equals(this.selectionSource);
    }

    /**
     * 选入回归范围
     */
    public void selectForRegression() {
        this.selectedForRegression = SelectedStatus.SELECTED.getValue();
    }

    /**
     * 取消回归范围选择
     */
    public void deselectFromRegression() {
        this.selectedForRegression = SelectedStatus.NOT_SELECTED.getValue();
    }

    /**
     * 判断是否已选入回归范围
     * <p>
     * 方法名不能以 is/get 加字段名开头，否则会与 Lombok 生成的
     * {@code getSelectedForRegression()} 构成 JavaBeans 歧义 getter,
     * 导致 MyBatis 反射直接抛异常
     *
     * @return 已选入回归范围时返回 true
     */
    public boolean selectedInRegression() {
        return SelectedStatus.isSelected(this.selectedForRegression);
    }

    /**
     * 判断是否为前端类型
     *
     * @return 为前端类型时返回 true
     */
    public boolean isFrontend() {
        return CodeAnalysisScopeType.isFrontend(this.scopeType);
    }

    /**
     * 判断是否为后端类型
     *
     * @return 为后端类型时返回 true
     */
    public boolean isBackend() {
        return CodeAnalysisScopeType.isBackend(this.scopeType);
    }

    /**
     * 判断是否为符号级条目
     * <p>
     * 符号条目用于追溯变更文件内的方法/类型，不是真实的回归范围，不应计入范围统计。
     *
     * @return 为符号级条目时返回 true
     */
    public boolean isSymbolScope() {
        return ImpactKind.SYMBOL.getCode().equals(this.impactKind)
                || ImpactKind.CHANGED_SYMBOL.getCode().equals(this.impactKind);
    }

    /**
     * 生成回归入选原因
     * <p>
     * 依据影响类型与持久化标记解释当前结论，供查询侧直接展示，不在前端重复实现规则。
     *
     * @return 可读的入选/未入选原因
     */
    public String regressionSelectionReason() {
        return RegressionSelectionPolicy.explain(this.impactKind, selectedInRegression());
    }

}