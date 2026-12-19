package com.dwl.model.domain.test_management.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.dwl.common.ddd.Entity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.io.Serial;

/**
 * 用例标签关联实体
 * <p>
 * TestCase 聚合根内的实体，用例与标签的多对多关联。
 *
 * @Author ByDWL
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@TableName("case_tag_relation")
@Schema(description = """
        用例标签关联实体
        
        TestCase 聚合根内的实体，用例与标签的多对多关联。
        """)
public class CaseTagRelation extends Entity<Long> {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 用例 ID
     */
    @Schema(description = "用例 ID",
            example = "1")
    private Long caseId;

    /**
     * 标签 ID
     */
    @Schema(description = "标签 ID",
            example = "1")
    private Long tagId;

    /**
     * 工厂方法：创建用例标签关联
     *
     * @param caseId 用例 ID
     * @param tagId  标签 ID
     * @return 新关联实体
     */
    public static CaseTagRelation create(Long caseId, Long tagId) {
        return CaseTagRelation.builder().caseId(caseId).tagId(tagId).build();
    }

}
