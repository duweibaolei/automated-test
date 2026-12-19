package com.dwl.service.test_management.application.command.testcase;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 删除测试用例命令
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "删除测试用例命令")
public class DeleteTestCaseCommand implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 用例 ID
     */
    @NotNull(message = "用例 ID 不能为空")
    @Schema(description = "用例 ID",
            example = "1",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private Long caseId;
}
