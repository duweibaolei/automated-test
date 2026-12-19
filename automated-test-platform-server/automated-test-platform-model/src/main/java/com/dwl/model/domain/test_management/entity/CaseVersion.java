package com.dwl.model.domain.test_management.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.dwl.common.ddd.Entity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.io.Serial;

/**
 * 用例版本历史实体
 * <p>
 * TestCase 聚合根内的实体，保存测试用例每次修改的不可变快照版本。
 *
 * @Author ByDWL
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@TableName("case_version")
@Schema(description = """
        用例版本历史实体
        
        TestCase 聚合根内的实体，保存测试用例每次修改的不可变快照版本。
        """)
public class CaseVersion extends Entity<Long> {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 用例 ID
     */
    @Schema(description = "用例 ID",
            example = "1")
    private Long caseId;

    /**
     * 版本号
     */
    @Schema(description = "版本号",
            example = "1")
    private Integer version;

    /**
     * 用例快照（JSON，包含完整步骤数据）
     */
    @Schema(description = "用例快照（JSON，包含完整步骤数据）")
    private String snapshotJson;

    /**
     * 变更摘要
     */
    @Schema(description = "变更摘要")
    private String changeSummary;

    /**
     * 修改人 ID
     */
    @Schema(description = "修改人 ID")
    private Long modifiedBy;

    /**
     * 工厂方法：创建用例版本
     *
     * @param caseId        用例 ID
     * @param version       版本号
     * @param snapshotJson  用例快照（JSON）
     * @param changeSummary 变更摘要
     * @param modifiedBy    修改人 ID
     * @return 新版本实体
     */
    public static CaseVersion create(Long caseId, Integer version, String snapshotJson,
                                     String changeSummary, Long modifiedBy) {
        return CaseVersion.builder()
                .caseId(caseId).version(version).snapshotJson(snapshotJson)
                .changeSummary(changeSummary).modifiedBy(modifiedBy).build();
    }

}
