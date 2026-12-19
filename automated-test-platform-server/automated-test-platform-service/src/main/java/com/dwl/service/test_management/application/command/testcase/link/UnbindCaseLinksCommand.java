package com.dwl.service.test_management.application.command.testcase.link;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 解绑用例链路命令
 * <p>
 * linkId 为 null 表示清空该用例的全部链路绑定
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        解绑用例链路命令
        
        linkId 为 null 表示清空该用例的全部链路绑定
        """)
public class UnbindCaseLinksCommand implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 用例 ID
     */
    @Schema(description = "用例 ID",
            example = "1")
    @NotNull(message = "用例 ID 不能为空")
    private Long caseId;

    /**
     * 待解绑的链路 ID，为空表示清空全部
     */
    @Schema(description = "待解绑的链路 ID，为空表示清空全部",
            example = "1")
    private Long linkId;
}
