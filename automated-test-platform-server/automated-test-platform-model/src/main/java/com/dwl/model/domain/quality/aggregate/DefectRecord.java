package com.dwl.model.domain.quality.aggregate;

import com.baomidou.mybatisplus.annotation.TableName;
import com.dwl.common.ddd.AggregateRoot;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.enums.quality.DefectSeverity;
import com.dwl.common.enums.quality.DefectStatus;
import com.dwl.common.exception.BusinessException;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.io.Serial;
import java.time.LocalDateTime;

/**
 * 缺陷记录聚合根
 * <p>
 * 质量报表域的聚合根，管理测试过程中发现的缺陷生命周期
 * 业务规则：缺陷状态机{@link DefectStatus}、严重等级管理、关联追溯
 *
 * @Author ByDWL
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@TableName("defect_record")
@Schema(description = """
        缺陷记录聚合根
        
        质量报表域的聚合根，管理测试过程中发现的缺陷生命周期
        业务规则：缺陷状态机{@link DefectStatus}、严重等级管理、关联追溯
        """)
public class DefectRecord extends AggregateRoot<Long> {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 缺陷编号
     */
    @Schema(description = "缺陷编号",
            example = "BUG-001")
    private String defectNo;

    /**
     * 缺陷标题
     */
    @Schema(description = "缺陷标题",
            example = "登录页面提交按钮无响应")
    private String defectTitle;

    /**
     * 严重等级
     */
    @Schema(description = "严重等级",
            example = "major",
            implementation = DefectSeverity.class)
    private String severity;

    /**
     * 缺陷描述
     */
    @Schema(description = "缺陷描述")
    private String description;

    /**
     * 关联执行记录 ID
     */
    @Schema(description = "关联执行记录 ID")
    private Long executionId;

    /**
     * 关联用例 ID
     */
    @Schema(description = "关联用例 ID")
    private Long caseId;

    /**
     * 关联提交 ID
     */
    @Schema(description = "关联提交 ID")
    private Long commitId;

    /**
     * 关联报告 ID
     */
    @Schema(description = "关联报告 ID")
    private Long reportId;

    /**
     * 状态
     */
    @Schema(description = "状态",
            example = "open",
            implementation = DefectStatus.class)
    private String status;

    /**
     * 录入人 ID
     */
    @Schema(description = "录入人 ID",
            example = "1")
    private Long createdBy;

    /**
     * 解决人 ID
     */
    @Schema(description = "解决人 ID")
    private Long resolvedBy;

    /**
     * 解决时间
     */
    @Schema(description = "解决时间")
    private LocalDateTime resolvedAt;

    /* ================================================================
     * 业务方法
     * ================================================================ */

    /**
     * 工厂方法：创建缺陷记录
     *
     * @param defectNo    缺陷编号
     * @param defectTitle 缺陷标题
     * @param severity    严重等级
     * @param description 缺陷描述
     * @param executionId 关联执行记录 ID
     * @param caseId      关联用例 ID
     * @param commitId    关联提交 ID
     * @param reportId    关联报告 ID
     * @param createdBy   录入人 ID
     * @return 新缺陷记录
     */
    public static DefectRecord create(String defectNo, String defectTitle, String severity, String description,
                                      Long executionId, Long caseId, Long commitId, Long reportId, Long createdBy) {
        return DefectRecord.builder()
                .defectNo(defectNo).defectTitle(defectTitle).severity(severity).description(description)
                .executionId(executionId).caseId(caseId).commitId(commitId).reportId(reportId)
                .createdBy(createdBy).status(DefectStatus.OPEN.getCode()).build();
    }

    /**
     * 创建致命缺陷
     *
     * @param defectNo    缺陷编号
     * @param defectTitle 缺陷标题
     * @param description 缺陷描述
     * @param executionId 关联执行记录 ID
     * @param caseId      关联用例 ID
     * @param createdBy   录入人 ID
     * @return 致命缺陷
     */
    public static DefectRecord createCritical(String defectNo, String defectTitle, String description,
                                              Long executionId, Long caseId, Long createdBy) {
        return create(defectNo, defectTitle, DefectSeverity.CRITICAL.getCode(), description,
                executionId, caseId, null, null, createdBy);
    }

    /**
     * 解决缺陷
     *
     * @param resolvedBy 解决人 ID
     */
    public void resolve(Long resolvedBy) {
        if (!DefectStatus.OPEN.getCode().equals(this.status)) {
            throw new BusinessException(ErrorCode.DEFECT_STATUS_CONFLICT,
                    "只有 OPEN 状态的缺陷才能解决，当前状态：" + this.status);
        }
        this.status = DefectStatus.RESOLVED.getCode();
        this.resolvedBy = resolvedBy;
        this.resolvedAt = LocalDateTime.now();
    }

    /**
     * 关闭缺陷
     */
    public void close() {
        if (!DefectStatus.RESOLVED.getCode().equals(this.status)) {
            throw new BusinessException(ErrorCode.DEFECT_STATUS_CONFLICT,
                    "只有 RESOLVED 状态的缺陷才能关闭，当前状态：" + this.status);
        }
        this.status = DefectStatus.CLOSED.getCode();
    }

    /**
     * 重新打开缺陷
     */
    public void reopen() {
        this.status = DefectStatus.REOPENED.getCode();
        this.resolvedBy = null;
        this.resolvedAt = null;
    }

    /**
     * 延期处理缺陷
     */
    public void defer() {
        this.status = DefectStatus.DEFERRED.getCode();
    }

    /**
     * 判断是否为活跃缺陷
     *
     * @return true 表示活跃缺陷，否则为 false
     */
    public boolean isActive() {
        return DefectStatus.isActive(this.status);
    }

    /**
     * 判断是否为高优先级缺陷
     *
     * @return true 表示高优先级缺陷，否则为 false
     */
    public boolean isHighPriority() {
        return DefectSeverity.isHighPriority(this.severity);
    }

}
