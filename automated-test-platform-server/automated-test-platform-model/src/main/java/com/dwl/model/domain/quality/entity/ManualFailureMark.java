package com.dwl.model.domain.quality.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.dwl.common.ddd.Entity;
import com.dwl.common.enums.quality.FailureReason;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.io.Serial;
import java.time.LocalDateTime;

/**
 * 手动失败原因标记实体
 * <p>
 * TestReport 聚合内的实体，记录手动标记的测试失败原因
 *
 * @Author ByDWL
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@TableName("manual_failure_mark")
@Schema(description = """
        手动失败原因标记实体
        
        TestReport 聚合内的实体，记录手动标记的测试失败原因
        """)
public class ManualFailureMark extends Entity<Long> {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 执行记录 ID
     */
    @Schema(description = "执行记录 ID")
    private Long executionId;

    /**
     * 失败原因
     * <p>
     * - bug: 真实缺陷，需要修复
     * - flaky: 不稳定用例，需要治理
     * - env: 环境问题，需要优化环境配置
     */
    @Schema(description = """
            失败原因
            - bug: 真实缺陷，需要修复
            - flaky: 不稳定用例，需要治理
            - env: 环境问题，需要优化环境配置
            """,
            example = "bug",
            implementation = FailureReason.class)
    private String failureReason;

    /**
     * 补充说明
     */
    @Schema(description = "补充说明")
    private String description;

    /**
     * 标记人 ID
     */
    @Schema(description = "标记人 ID")
    private Long markedBy;

    /**
     * 标记时间
     */
    @Schema(description = "标记时间")
    private LocalDateTime markedAt;

    /**
     * 工厂方法：创建手动失败标记
     *
     * @param executionId   执行记录 ID
     * @param failureReason 失败原因
     * @param description   补充说明
     * @param markedBy      标记人 ID
     * @return 新手动失败标记
     * @throws IllegalArgumentException 当失败原因不合法时
     */
    public static ManualFailureMark create(Long executionId, String failureReason, String description, Long markedBy) {
        // 验证失败原因是否合法
        if (!FailureReason.exists(failureReason)) {
            throw new IllegalArgumentException("无效的失败原因：" + failureReason);
        }

        return ManualFailureMark.builder()
                .executionId(executionId)
                .failureReason(failureReason)
                .description(description)
                .markedBy(markedBy)
                .markedAt(LocalDateTime.now())
                .build();
    }

    /**
     * 更新失败原因
     *
     * @param newReason   新失败原因
     * @param description 补充说明
     * @param markedBy    标记人 ID
     * @throws IllegalArgumentException 当失败原因不合法时
     */
    public void updateReason(String newReason, String description, Long markedBy) {
        if (!FailureReason.exists(newReason)) {
            throw new IllegalArgumentException("无效的失败原因：" + newReason);
        }
        this.failureReason = newReason;
        this.description = description;
        this.markedBy = markedBy;
        this.markedAt = LocalDateTime.now();
    }

}
