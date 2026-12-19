package com.dwl.service.code_analysis.application.vo.impactgraph;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 影响关系图视图对象
 * <p>
 * 文件节点到影响范围节点的有向图，供分析详情页渲染
 *
 * @Author ByDWL
 */
@Data
@Builder
@Schema(description = """
        影响关系图视图对象
        
        文件节点到影响范围节点的有向图，供分析详情页渲染
        """)
public class ImpactGraphVO implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 节点列表
     */
    @Schema(description = "节点列表")
    private List<ImpactGraphNodeVO> nodes;

    /**
     * 边列表
     */
    @Schema(description = "边列表")
    private List<ImpactGraphEdgeVO> edges;

    /**
     * 图元信息
     */
    @Schema(description = "图元信息")
    private ImpactGraphMetaVO meta;
}
