package com.dwl.service.test_management.application.query;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 用例版本列表查询
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "用例版本列表查询")
public class CaseVersionListQuery implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 用例 ID
     */
    @Schema(description = "用例 ID",
            example = "1",
            requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "用例 ID 不能为空")
    private Long caseId;
}
