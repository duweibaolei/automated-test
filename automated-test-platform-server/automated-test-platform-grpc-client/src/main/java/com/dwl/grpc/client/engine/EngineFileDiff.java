package com.dwl.grpc.client.engine;

import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 引擎文件差异
 * <p>
 * 单个文件的差异统计、补丁片段与行号明细，已脱离 protobuf 类型
 *
 * @param filePath     文件路径
 * @param changeType   变更类型：added/modified/deleted/renamed/unknown
 * @param additions    新增行数
 * @param deletions    删除行数
 * @param patch        补丁片段，无内容时为空串
 * @param addedLines   新增行号
 * @param removedLines 删除行号
 * @Author ByDWL
 */
@Schema(description = """
        引擎文件差异
        
        单个文件的差异统计、补丁片段与行号明细，已脱离 protobuf 类型
        """)
public record EngineFileDiff(
        String filePath,
        String changeType,
        int additions,
        int deletions,
        String patch,
        List<Integer> addedLines,
        List<Integer> removedLines
) implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
}
