package com.dwl.model.domain.code_analysis.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.dwl.common.ddd.Entity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.io.Serial;

/**
 * 变更分析与提交关联实体
 * <p>
 * ChangeAnalysis 聚合根内的实体，表示变更分析与 Git 提交记录的多对多关联
 * 外部不能直接操作此实体，必须通过 ChangeAnalysis 聚合根的方法
 *
 * @Author ByDWL
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@TableName("change_analysis_commit")
@Schema(description = """
        变更分析与提交关联实体
        
        ChangeAnalysis 聚合根内的实体，表示变更分析与 Git 提交记录的多对多关联
        外部不能直接操作此实体，必须通过 ChangeAnalysis 聚合根的方法
        """)
public class ChangeAnalysisCommit extends Entity<Long> {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 分析 ID
     */
    @Schema(description = "分析 ID",
            example = "1")
    private Long analysisId;

    /**
     * 提交记录 ID
     */
    @Schema(description = "提交记录 ID",
            example = "1")
    private Long commitId;


    /**
     * 工厂方法：创建变更分析与提交关联
     *
     * @param analysisId 分析 ID
     * @param commitId   提交记录 ID
     * @return 新关联
     */
    public static ChangeAnalysisCommit create(Long analysisId, Long commitId) {
        return ChangeAnalysisCommit.builder()
                .analysisId(analysisId)
                .commitId(commitId)
                .build();
    }

}
