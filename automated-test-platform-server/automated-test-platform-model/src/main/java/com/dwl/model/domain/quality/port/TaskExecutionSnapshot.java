package com.dwl.model.domain.quality.port;


import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serial;
import java.io.Serializable;

/**
 * 任务执行记录快照
 * <p>
 * 报告生成只需要执行记录 ID 与状态来建立报告关联，不暴露执行域聚合根；
 * 重试序号供「每用例最终执行」筛选，只作为口径数据不进入展示契约
 *
 * @param executionId 执行记录 ID
 * @param caseId      用例 ID
 * @param status      执行状态
 * @param retryIndex  重试序号，空值按首次执行处理
 * @Author ByDWL
 */
@Schema(description = """
        任务执行记录快照
        
        报告生成只需要执行记录 ID 与状态来建立报告关联，不暴露执行域聚合根
        """)
public record TaskExecutionSnapshot(
        @Schema(description = "执行记录 ID") Long executionId,
        @Schema(description = "用例 ID") Long caseId,
        @Schema(description = "执行状态") String status,
        @Schema(description = "重试序号，空值按首次执行处理") Integer retryIndex
) implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
}
