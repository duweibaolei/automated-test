package com.dwl.service.code_analysis.application.vo.impactgraph;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 影响关系图边
 *
 * @Author ByDWL
 */
@Data
@Builder
@Schema(description = "影响关系图边")
public class ImpactGraphEdgeVO implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 起点节点 ID
     */
    @Schema(description = "起点节点 ID",
            example = "file:src/main/java/com/demo/UserService.java")
    private String from;

    /**
     * 终点节点 ID
     */
    @Schema(description = "终点节点 ID",
            example = "scope:1001")
    private String to;

    /**
     * 边类型，复用影响类型 impact_kind
     */
    @Schema(description = "边类型，复用影响类型 impact_kind",
            example = "direct_dependent")
    private String kind;

    /**
     * 影响依据
     */
    @Schema(description = "影响依据",
            example = "UserController.java:3 imports com.demo.service.UserService")
    private String evidence;
}
