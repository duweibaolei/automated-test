package com.dwl.service.code_analysis.application.vo.impactgraph;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 影响关系图节点
 *
 * @Author ByDWL
 */
@Data
@Builder
@Schema(description = "影响关系图节点")
public class ImpactGraphNodeVO implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 节点 ID，文件节点以 file: 前缀，范围节点以 scope: 前缀
     */
    @Schema(description = "节点 ID，文件节点以 file: 前缀，范围节点以 scope: 前缀",
            example = "file:src/main/java/com/demo/UserService.java")
    private String id;

    /**
     * 节点类型：file 或 CodeAnalysisScopeType 枚举编码
     */
    @Schema(description = "节点类型：file 或 CodeAnalysisScopeType 枚举编码",
            example = "backend_service")
    private String type;

    /**
     * 节点名称，文件节点取文件名，范围节点取范围名称
     */
    @Schema(description = "节点名称，文件节点取文件名，范围节点取范围名称",
            example = "UserService.java")
    private String name;

    /**
     * 节点路径
     */
    @Schema(description = "节点路径",
            example = "src/main/java/com/demo/UserService.java")
    private String path;

    /**
     * 是否变更产生方：文件节点是否在变更文件列表中，范围节点是否为 changed_file 类型
     */
    @Schema(description = "是否变更产生方：文件节点是否在变更文件列表中，范围节点是否为 changed_file 类型",
            example = "true")
    private boolean changed;
}
