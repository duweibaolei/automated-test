package com.dwl.model.domain.test_management.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.dwl.common.ddd.Entity;
import com.dwl.common.enums.testmanagement.AffectedType;
import com.dwl.common.enums.testmanagement.HandlingStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.io.Serial;
import java.util.Objects;

/**
 * 用例与分析关联实体
 * <p>
 * TestCase 聚合根内的实体，用例与变更分析的多对多关联，包含受影响类型和处理状态。
 *
 * @Author ByDWL
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@TableName("case_analysis_relation")
@Schema(description = """
        用例与分析关联实体
        
        TestCase 聚合根内的实体，用例与变更分析的多对多关联，包含受影响类型和处理状态。
        """)
public class CaseAnalysisRelation extends Entity<Long> {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 用例 ID
     */
    @Schema(description = "用例 ID",
            example = "1")
    private Long caseId;

    /**
     * 分析 ID
     */
    @Schema(description = "分析 ID",
            example = "1")
    private Long analysisId;

    /**
     * 受影响类型
     */
    @Schema(description = "受影响类型",
            example = "modified",
            implementation = AffectedType.class)
    private String affectedType;

    /**
     * 处理状态
     */
    @Schema(description = "处理状态",
            example = "pending",
            implementation = HandlingStatus.class)
    private String handlingStatus;

    /**
     * 工厂方法：创建用例与分析关联
     *
     * @param caseId         用例 ID
     * @param analysisId     分析 ID
     * @param affectedType   受影响类型
     * @param handlingStatus 处理状态
     * @return 新关联实体
     * @throws IllegalArgumentException 当受影响类型或处理状态不合法时抛出
     */
    public static CaseAnalysisRelation create(Long caseId, Long analysisId, String affectedType, String handlingStatus) {
        if (!AffectedType.exists(affectedType)) {
            throw new IllegalArgumentException("无效的受影响类型：" + affectedType);
        }

        if (Objects.nonNull(handlingStatus) && !HandlingStatus.exists(handlingStatus)) {
            throw new IllegalArgumentException("无效的处理状态：" + handlingStatus);
        }

        return CaseAnalysisRelation.builder()
                .caseId(caseId).analysisId(analysisId)
                .affectedType(affectedType).handlingStatus(handlingStatus).build();
    }

    /**
     * 标记为已测试
     */
    public void markTested() {
        this.handlingStatus = HandlingStatus.TESTED.getCode();
    }

    /**
     * 标记为已绕过
     */
    public void markBypassed() {
        this.handlingStatus = HandlingStatus.BYPASSED.getCode();
    }

    /**
     * 更新处理状态
     *
     * @param newStatus 新处理状态
     * @throws IllegalArgumentException 当处理状态不合法时抛出
     */
    public void updateHandlingStatus(String newStatus) {
        if (!HandlingStatus.exists(newStatus)) {
            throw new IllegalArgumentException("无效的处理状态：" + newStatus);
        }
        this.handlingStatus = newStatus;
    }

}
