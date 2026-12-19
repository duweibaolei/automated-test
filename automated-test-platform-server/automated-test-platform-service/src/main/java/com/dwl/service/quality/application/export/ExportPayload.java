package com.dwl.service.quality.application.export;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 导出文件载荷
 * <p>
 * 包含下载文件名、响应内容类型与文件字节内容
 *
 * @param fileName    文件名
 * @param contentType 响应内容类型
 * @param content     文件字节内容
 * @Author ByDWL
 */
@Schema(description = """
        导出文件载荷
        
        包含下载文件名、响应内容类型与文件字节内容
        """)
public record ExportPayload(
        @Schema(description = "文件名") String fileName,
        @Schema(description = "内容类型") String contentType,
        @Schema(description = "文件字节") byte[] content) {
}
