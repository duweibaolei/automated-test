package com.dwl.model.domain.test_management.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.dwl.common.ddd.Entity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.io.Serial;

/**
 * 用例与测试数据集关联实体
 * <p>
 * TestCase 聚合根内的实体，用例与测试数据集的多对多关联；
 * 执行节点据此按用例获取参数化数据。
 *
 * @Author ByDWL
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@TableName("case_data_set_relation")
@Schema(description = """
        用例与测试数据集关联实体
        
        TestCase 聚合根内的实体，用例与测试数据集的多对多关联；
        执行节点据此按用例获取参数化数据。
        """)
public class CaseDataSetRelation extends Entity<Long> {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 用例 ID
     */
    @Schema(description = "用例 ID",
            example = "1")
    private Long caseId;

    /**
     * 数据集 ID
     */
    @Schema(description = "数据集 ID",
            example = "1")
    private Long dataSetId;

    /**
     * 工厂方法：创建用例与数据集关联
     *
     * @param caseId    用例 ID
     * @param dataSetId 数据集 ID
     * @return 新关联实体
     */
    public static CaseDataSetRelation create(Long caseId, Long dataSetId) {
        return CaseDataSetRelation.builder().caseId(caseId).dataSetId(dataSetId).build();
    }
}
