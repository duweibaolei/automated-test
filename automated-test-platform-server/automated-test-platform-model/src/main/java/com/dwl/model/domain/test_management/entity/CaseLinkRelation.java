package com.dwl.model.domain.test_management.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.dwl.common.ddd.Entity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.io.Serial;

/**
 * 用例与链路关联实体
 * <p>
 * TestCase 聚合根内的实体，用例与业务链路的多对多关联。
 *
 * @Author ByDWL
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@TableName("case_link_relation")
@Schema(description = """
        用例与链路关联实体
        
        TestCase 聚合根内的实体，用例与业务链路的多对多关联。
        """)
public class CaseLinkRelation extends Entity<Long> {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 用例 ID
     */
    @Schema(description = "用例 ID",
            example = "1")
    private Long caseId;

    /**
     * 链路 ID
     */
    @Schema(description = "链路 ID",
            example = "1")
    private Long linkId;

    /**
     * 工厂方法：创建用例与链路关联
     *
     * @param caseId 用例 ID
     * @param linkId 链路 ID
     * @return 新关联实体
     */
    public static CaseLinkRelation create(Long caseId, Long linkId) {
        return CaseLinkRelation.builder().caseId(caseId).linkId(linkId).build();
    }

}
