package com.dwl.service.test_management.application.vo.testcase.importing;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 用例导入模板视图
 * <p>
 * 承载模板文件名、内容类型与二进制内容，由 Controller 组装响应头
 *
 * @Author ByDWL
 */
@Data
@AllArgsConstructor
@Schema(description = """
        用例导入模板视图
        
        承载模板文件名、内容类型与二进制内容，由 Controller 组装响应头
        """)
public class TestCaseImportTemplateVO implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 附件文件名
     */
    @Schema(description = "附件文件名")
    private String fileName;

    /**
     * 内容类型
     */
    @Schema(description = "内容类型")
    private String contentType;

    /**
     * 模板内容
     */
    @Schema(description = "模板内容")
    private byte[] content;
}
