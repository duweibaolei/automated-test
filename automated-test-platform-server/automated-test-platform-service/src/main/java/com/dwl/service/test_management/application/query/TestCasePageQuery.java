package com.dwl.service.test_management.application.query;

import com.dwl.common.query.PageQuery;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import lombok.experimental.SuperBuilder;

import java.io.Serial;

/**
 * 测试用例分页查询
 *
 * @Author ByDWL
 */
@Data
@SuperBuilder
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Schema(description = "测试用例分页查询")
public class TestCasePageQuery extends PageQuery {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 用例编号或名称关键字
     */
    @Schema(description = "用例编号或名称关键字",
            example = "登录")
    private String keyword;

    /**
     * 所属模块（模糊）
     */
    @Schema(description = "所属模块（模糊）",
            example = "用户管理")
    private String moduleName;

    /**
     * 状态：active/unstable/disabled/draft
     */
    @Schema(description = "状态：active/unstable/disabled/draft",
            example = "active")
    private String status;

    /**
     * 优先级：P0/P1/P2
     */
    @Schema(description = "优先级：P0/P1/P2",
            example = "P1")
    private String priority;

    /**
     * 来源：auto/manual/hybrid
     */
    @Schema(description = "来源：auto/manual/hybrid",
            example = "manual")
    private String source;

    /**
     * 自动化状态：automated/partial/manual/unknown
     */
    @Schema(description = "自动化状态：automated/partial/manual/unknown",
            example = "manual")
    private String automationStatus;
}
