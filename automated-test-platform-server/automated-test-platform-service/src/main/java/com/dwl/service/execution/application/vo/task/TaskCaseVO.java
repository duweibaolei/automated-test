package com.dwl.service.execution.application.vo.task;

import com.dwl.common.enums.CaseStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 任务关联用例视图对象
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "任务关联用例视图对象")
public class TaskCaseVO implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 用例 ID
     */
    @Schema(description = "用例 ID")
    private Long caseId;

    /**
     * 用例编号
     */
    @Schema(description = "用例编号",
            example = "TC-0001")
    private String caseNo;

    /**
     * 用例名称
     */
    @Schema(description = "用例名称",
            example = "用户登录 - 正常流程")
    private String caseName;

    /**
     * 用例状态
     */
    @Schema(description = "用例状态",
            example = "active",
            implementation = CaseStatus.class)
    private String status;
}
