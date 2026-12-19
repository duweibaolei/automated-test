package com.dwl.model.domain.execution.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.dwl.common.ddd.Entity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.io.Serial;

/**
 * 任务与用例关联实体
 * <p>
 * TestTask 聚合根内的实体，测试任务与用例的多对多关联
 *
 * @Author ByDWL
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@TableName("task_case_relation")
@Schema(description = """
        任务与用例关联实体
        
        TestTask 聚合根内的实体，测试任务与用例的多对多关联
        """)
public class TaskCaseRelation extends Entity<Long> {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 任务 ID
     */
    @Schema(description = "任务 ID",
            example = "1")
    private Long taskId;

    /**
     * 用例 ID
     */
    @Schema(description = "用例 ID",
            example = "1")
    private Long caseId;

    /**
     * 工厂方法：创建任务与用例关联
     *
     * @param taskId 任务 ID
     * @param caseId 用例 ID
     * @return 新关联
     */
    public static TaskCaseRelation create(Long taskId, Long caseId) {
        return TaskCaseRelation.builder()
                .taskId(taskId)
                .caseId(caseId)
                .build();
    }

}
