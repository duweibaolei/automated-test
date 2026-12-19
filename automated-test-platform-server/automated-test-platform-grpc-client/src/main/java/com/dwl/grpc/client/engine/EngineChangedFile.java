package com.dwl.grpc.client.engine;

import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 引擎变更文件明细
 * <p>
 * 影响分析入参中的单个变更文件，携带行号明细作为引擎的种子集合
 *
 * @param filePath     文件路径
 * @param addedLines   新增行号
 * @param removedLines 删除行号
 * @Author ByDWL
 */
@Schema(description = """
        引擎变更文件明细
        
        影响分析入参中的单个变更文件，携带行号明细作为引擎的种子集合
        """)
public record EngineChangedFile(
        String filePath,
        List<Integer> addedLines,
        List<Integer> removedLines
) implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
}
