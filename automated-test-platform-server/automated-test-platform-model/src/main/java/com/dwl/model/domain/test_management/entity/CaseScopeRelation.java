package com.dwl.model.domain.test_management.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.dwl.common.ddd.Entity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.io.Serial;

/**
 * 用例与影响范围匹配规则实体
 * <p>
 * TestCase 聚合根内的实体，声明用例覆盖的源码路径模式，供变更分析完成事件圈选受影响用例。
 * scopePathPattern 支持精确值或以 * 结尾的前缀匹配。
 *
 * @Author ByDWL
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@TableName("case_scope_relation")
@Schema(description = """
        用例与影响范围匹配规则实体
        
        TestCase 聚合根内的实体，声明用例覆盖的源码路径模式，供变更分析完成事件圈选受影响用例。
        scopePathPattern 支持精确值或以 * 结尾的前缀匹配。
        """)
public class CaseScopeRelation extends Entity<Long> {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 用例 ID
     */
    @Schema(description = "用例 ID",
            example = "1")
    private Long caseId;

    /**
     * 范围类型：frontend_page/frontend_component/backend_api/backend_service/database_table
     */
    @Schema(description = "范围类型：frontend_page/frontend_component/backend_api/backend_service/database_table",
            example = "backend_service")
    private String scopeType;

    /**
     * 范围路径模式：精确值或以 * 结尾的前缀
     */
    @Schema(description = "范围路径模式：精确值或以 * 结尾的前缀",
            example = "src/service/*")
    private String scopePathPattern;

    /**
     * 工厂方法：创建覆盖范围规则
     *
     * @param caseId           用例 ID
     * @param scopeType        范围类型
     * @param scopePathPattern 范围路径模式
     * @return 新覆盖范围规则
     */
    public static CaseScopeRelation create(Long caseId, String scopeType, String scopePathPattern) {
        return CaseScopeRelation.builder()
                .caseId(caseId)
                .scopeType(scopeType)
                .scopePathPattern(scopePathPattern)
                .build();
    }
}
