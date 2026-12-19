package com.dwl.service.test_management.application.command.testcase.tag;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 批量绑定用例标签命令
 * <p>
 * 追加式批量语义：为选中的多个用例统一追加同一组标签，重复绑定幂等；
 * 覆盖式替换请先清空再绑定
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        批量绑定用例标签命令
        
        追加式批量语义：为选中的多个用例统一追加同一组标签，重复绑定幂等；
        覆盖式替换请先清空再绑定
        """)
public class BatchBindCaseTagsCommand implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 待绑定的用例 ID 列表
     */
    @NotEmpty(message = "用例 ID 列表不能为空")
    @Schema(description = "待绑定的用例 ID 列表",
            example = "[1, 2]",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private List<Long> caseIds;

    /**
     * 待绑定的标签 ID 列表
     */
    @NotEmpty(message = "标签 ID 列表不能为空")
    @Schema(description = "待绑定的标签 ID 列表",
            example = "[1, 2]",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private List<Long> tagIds;
}
