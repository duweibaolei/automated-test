package com.dwl.model.domain.quality.aggregate;

import com.baomidou.mybatisplus.annotation.TableName;
import com.dwl.common.ddd.AggregateRoot;
import com.dwl.common.enums.CaseStatus;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.enums.SelectedStatus;
import com.dwl.common.enums.SourceType;
import com.dwl.common.enums.quality.ReportType;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.quality.entity.AiRootCause;
import com.dwl.model.domain.quality.entity.ManualFailureMark;
import com.dwl.model.domain.quality.entity.ReportExecutionRelation;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.io.Serial;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * 测试报告聚合根
 * <p>
 * 质量报表域的核心聚合根，封装测试报告的业务规则
 * 包含：统计数据、AI 分析、手动结论、执行记录关联、AI 根因分析、手动失败标记
 *
 * @Author ByDWL
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@TableName("test_report")
@Schema(description = """
        测试报告聚合根
        
        质量报表域的核心聚合根，封装测试报告的业务规则
        包含：统计数据、AI 分析、手动结论、执行记录关联、AI 根因分析、手动失败标记
        """)
public class TestReport extends AggregateRoot<Long> {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 报告编号
     */
    @Schema(description = "报告编号",
            example = "RPT-20260101-0001")
    private String reportNo;

    /**
     * 关联任务 ID
     */
    @Schema(description = "关联任务 ID",
            example = "1")
    private Long taskId;

    /**
     * 代表执行记录 ID，任务报告按执行记录保证唯一
     */
    @Schema(description = "代表执行记录 ID，任务报告按执行记录保证唯一")
    private Long executionId;

    /**
     * 任务执行次数，同一任务重跑时递增
     */
    @Schema(description = "任务执行次数，同一任务重跑时递增",
            example = "1")
    private Integer attemptNo;

    /**
     * 报告类型
     */
    @Schema(description = "报告类型",
            example = "task",
            implementation = ReportType.class)
    private String reportType;

    /**
     * 触发来源
     */
    @Schema(description = "触发来源",
            example = "auto",
            implementation = SourceType.class)
    private String triggerSource;

    /**
     * 总用例数
     */
    @Schema(description = "总用例数",
            example = "10")
    private Integer totalCount;

    /**
     * 通过数
     */
    @Schema(description = "通过数",
            example = "8")
    private Integer passCount;

    /**
     * 失败数
     */
    @Schema(description = "失败数",
            example = "1")
    private Integer failCount;

    /**
     * 跳过数
     */
    @Schema(description = "跳过数",
            example = "1")
    private Integer skipCount;

    /**
     * 通过率（%）
     */
    @Schema(description = "通过率（%）",
            example = "80.00")
    private BigDecimal passRate;

    /**
     * 总执行耗时
     */
    @Schema(description = "总执行耗时")
    private Long durationMs;

    /**
     * AI 分析摘要
     */
    @Schema(description = "AI 分析摘要")
    private String aiSummary;

    /**
     * AI 修复建议
     */
    @Schema(description = "AI 修复建议")
    private String aiSuggestion;

    /**
     * AI 是否完成分析
     */
    @Schema(description = "AI 是否完成分析",
            example = "0",
            implementation = SelectedStatus.class)
    private Integer aiAnalyzed;

    /**
     * 手动调整的报告结论
     */
    @Schema(description = "手动调整的报告结论")
    private String manualConclusion;

    /**
     * 手动补充测试备注
     */
    @Schema(description = "手动补充测试备注")
    private String manualRemark;

    /**
     * 状态
     */
    @Schema(description = "状态",
            example = "draft",
            implementation = CaseStatus.class)
    private String status;

    /**
     * 执行记录关联列表
     */
    @Schema(description = "执行记录关联列表")
    @Builder.Default
    private transient List<ReportExecutionRelation> executionRelations = new ArrayList<>();

    /**
     * AI 根因分析列表
     */
    @Schema(description = "AI 根因分析列表")
    @Builder.Default
    private transient List<AiRootCause> aiRootCauses = new ArrayList<>();

    /**
     * 手动失败标记列表
     */
    @Schema(description = "手动失败标记列表")
    @Builder.Default
    private transient List<ManualFailureMark> manualFailureMarks = new ArrayList<>();

    /* ================================================================
     * 业务方法
     * ================================================================ */

    /**
     * 工厂方法：创建测试报告
     *
     * @param reportNo      报告编号
     * @param taskId        关联任务 ID
     * @param reportType    报告类型
     * @param triggerSource 触发来源
     * @param totalCount    总用例数
     * @param passCount     通过数
     * @param failCount     失败数
     * @param skipCount     跳过数
     * @param passRate      通过率
     * @param durationMs    总执行耗时
     * @return 新测试报告
     */
    public static TestReport create(String reportNo, Long taskId, String reportType, String triggerSource,
                                    Integer totalCount, Integer passCount, Integer failCount, Integer skipCount,
                                    BigDecimal passRate, Long durationMs) {
        return TestReport.builder()
                .reportNo(reportNo).taskId(taskId).reportType(reportType).triggerSource(triggerSource)
                .totalCount(totalCount).passCount(passCount).failCount(failCount).skipCount(skipCount)
                .passRate(passRate).durationMs(durationMs).aiAnalyzed(SelectedStatus.NOT_SELECTED.getValue())
                .status(CaseStatus.DRAFT.getCode())
                .executionRelations(new ArrayList<>()).aiRootCauses(new ArrayList<>()).manualFailureMarks(new ArrayList<>())
                .build();
    }

    /**
     * 创建任务报告
     *
     * @param reportNo      报告编号
     * @param taskId        关联任务 ID
     * @param triggerSource 触发来源
     * @param totalCount    总用例数
     * @param passCount     通过数
     * @param failCount     失败数
     * @param skipCount     跳过数
     * @param passRate      通过率
     * @param durationMs    总执行耗时
     * @return 任务报告
     */
    public static TestReport createTaskReport(String reportNo, Long taskId, String triggerSource,
                                              Integer totalCount, Integer passCount, Integer failCount,
                                              Integer skipCount, BigDecimal passRate, Long durationMs) {
        return createTaskReport(reportNo, taskId, triggerSource, null, 1,
                totalCount, passCount, failCount, skipCount, passRate, durationMs);
    }

    /**
     * 创建任务报告 (带执行记录与执行次数)
     *
     * @param reportNo      报告编号
     * @param taskId        任务 ID
     * @param triggerSource 触发来源
     * @param executionId   代表执行记录 ID
     * @param attemptNo     执行次数
     * @param totalCount    总用例数
     * @param passCount     通过数
     * @param failCount     失败数
     * @param skipCount     跳过数
     * @param passRate      通过率
     * @param durationMs    执行耗时
     * @return 任务报告
     */
    public static TestReport createTaskReport(String reportNo, Long taskId, String triggerSource,
                                              Long executionId, Integer attemptNo,
                                              Integer totalCount, Integer passCount, Integer failCount,
                                              Integer skipCount, BigDecimal passRate, Long durationMs) {
        TestReport report = create(reportNo, taskId, ReportType.TASK.getCode(), triggerSource,
                totalCount, passCount, failCount, skipCount, passRate, durationMs);
        report.executionId = executionId;
        report.attemptNo = Objects.isNull(attemptNo) ? 1 : attemptNo;
        return report;
    }

    /**
     * 添加执行记录关联
     *
     * @param executionId 执行记录 ID
     */
    public void addExecutionRelation(Long executionId) {
        this.executionRelations.add(ReportExecutionRelation.create(this.id, executionId));
    }

    /**
     * 添加 AI 根因分析
     *
     * @param executionId   执行记录 ID
     * @param possibleCause 可能原因
     * @param confidence    置信度
     * @param fixSuggestion 修复建议
     * @param modelVersion  模型版本
     */
    public void addAiRootCause(Long executionId, String possibleCause, Integer confidence, String fixSuggestion, String modelVersion) {
        this.aiRootCauses.add(AiRootCause.create(executionId, this.id, possibleCause, confidence, fixSuggestion, modelVersion));
        this.aiAnalyzed = SelectedStatus.SELECTED.getValue();
    }

    /**
     * 添加手动失败标记
     *
     * @param executionId   执行记录 ID
     * @param failureReason 失败原因
     * @param description   描述
     * @param markedBy      标记人 ID
     */
    public void addManualFailureMark(Long executionId, String failureReason, String description, Long markedBy) {
        this.manualFailureMarks.add(ManualFailureMark.create(executionId, failureReason, description, markedBy));
    }

    /**
     * 更新手动结论
     *
     * @param conclusion 结论
     * @param remark     备注
     */
    public void updateManualConclusion(String conclusion, String remark) {
        this.manualConclusion = conclusion;
        this.manualRemark = remark;
    }

    /**
     * 发布报告
     */
    public void publish() {
        if (!CaseStatus.DRAFT.getCode().equals(this.status)) {
            throw new BusinessException(ErrorCode.REPORT_STATUS_CONFLICT,
                    "只有 DRAFT 状态的报告才能发布，当前状态：" + this.status);
        }
        this.status = CaseStatus.PUBLISHED.getCode();
    }

    /**
     * 获取执行记录关联列表
     *
     * @return 不可变执行记录关联列表
     */
    public List<ReportExecutionRelation> getExecutionRelations() {
        return Collections.unmodifiableList(this.executionRelations);
    }

    /**
     * 获取 AI 根因分析列表
     *
     * @return 不可变 AI 根因分析列表
     */
    public List<AiRootCause> getAiRootCauses() {
        return Collections.unmodifiableList(this.aiRootCauses);
    }

    /**
     * 获取手动失败标记列表
     *
     * @return 不可变手动失败标记列表
     */
    public List<ManualFailureMark> getManualFailureMarks() {
        return Collections.unmodifiableList(this.manualFailureMarks);
    }

}
