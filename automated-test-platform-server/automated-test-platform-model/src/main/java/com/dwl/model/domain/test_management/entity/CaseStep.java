package com.dwl.model.domain.test_management.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.dwl.common.ddd.Entity;
import com.dwl.common.enums.execution.ActionType;
import com.dwl.common.enums.execution.AssertType;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.io.Serial;
import java.util.Objects;

/**
 * 用例步骤实体
 * <p>
 * TestCase 聚合根内的实体，定义测试用例的每一步操作和断言。
 *
 * @Author ByDWL
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@TableName("case_step")
@Schema(description = """
        用例步骤实体
        
        TestCase 聚合根内的实体，定义测试用例的每一步操作和断言。
        """)
public class CaseStep extends Entity<Long> {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 用例 ID
     */
    @Schema(description = "用例 ID",
            example = "1")
    private Long caseId;

    /**
     * 步骤顺序，从 1 开始
     */
    @Schema(description = "步骤顺序，从 1 开始",
            example = "1")
    private Integer stepOrder;

    /**
     * 操作元素 ID
     */
    @Schema(description = "操作元素 ID")
    private Long elementId;

    /**
     * 动作类型
     */
    @Schema(description = "动作类型",
            example = "click",
            implementation = ActionType.class)
    private String actionType;

    /**
     * 输入值（动作参数）
     */
    @Schema(description = "输入值（动作参数）")
    private String actionValue;

    /**
     * 断言类型
     */
    @Schema(description = "断言类型",
            example = "visible",
            implementation = AssertType.class)
    private String assertType;

    /**
     * 断言期望值
     */
    @Schema(description = "断言期望值")
    private String assertValue;

    /**
     * 等待超时时间（毫秒）
     */
    @Schema(description = "等待超时时间（毫秒）",
            example = "5000")
    private Integer waitTimeout;

    /**
     * 步骤描述
     */
    @Schema(description = "步骤描述")
    private String description;

    /**
     * 工厂方法：创建用例步骤
     *
     * @param caseId      用例 ID
     * @param stepOrder   步骤顺序
     * @param elementId   操作元素 ID
     * @param actionType  动作类型
     * @param actionValue 输入值
     * @param assertType  断言类型
     * @param assertValue 断言期望值
     * @param waitTimeout 等待超时时间
     * @return 新用例步骤
     * @throws IllegalArgumentException 当断言类型不合法时抛出
     */
    public static CaseStep create(Long caseId, Integer stepOrder, Long elementId, String actionType,
                                  String actionValue, String assertType, String assertValue, Integer waitTimeout) {
        if (Objects.nonNull(assertType) && !AssertType.exists(assertType)) {
            throw new IllegalArgumentException("无效的断言类型：" + assertType);
        }

        return CaseStep.builder()
                .caseId(caseId).stepOrder(stepOrder).elementId(elementId)
                .actionType(actionType).actionValue(actionValue)
                .assertType(assertType).assertValue(assertValue).waitTimeout(waitTimeout)
                .build();
    }

}
