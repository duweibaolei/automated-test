package com.dwl.service.test_management.application.command.testcase.importing;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 导入外部测试用例命令
 * <p>
 * 携带上传文件的原始名称、可选格式与二进制内容；preview=true 仅预览，false 落库
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        导入外部测试用例命令
        
        携带上传文件的原始名称、可选格式与二进制内容；preview=true 仅预览，false 落库
        """)
public class ImportTestCasesCommand implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 上传文件名
     */
    @Schema(description = "上传文件名")
    private String fileName;

    /**
     * 显式指定的格式 csv/json，为空时按扩展名识别
     */
    @Schema(description = "显式指定的格式 csv/json，为空时按扩展名识别")
    private String format;

    /**
     * 文件内容
     */
    @Schema(description = "文件内容")
    private byte[] content;

    /**
     * 是否仅预览
     */
    @Schema(description = "是否仅预览")
    private Boolean preview;
}
