package com.dwl.service.code_analysis.application.vo.impactgraph;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 影响关系图元信息
 *
 * @Author ByDWL
 */
@Data
@Builder
@Schema(description = "影响关系图元信息")
public class ImpactGraphMetaVO implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 分析 ID，以字符串返回避免雪花 ID 在 JS 端丢精度
     */
    @Schema(description = "分析 ID，以字符串返回避免雪花 ID 在 JS 端丢精度",
            example = "1001")
    private String analysisId;

    /**
     * 分析编号
     */
    @Schema(description = "分析编号",
            example = "CA-20260101-0001")
    private String analysisNo;

    /**
     * 节点数量
     */
    @Schema(description = "节点数量",
            example = "6")
    private int nodeCount;

    /**
     * 边数量
     */
    @Schema(description = "边数量",
            example = "5")
    private int edgeCount;

    /**
     * 变更文件数量
     */
    @Schema(description = "变更文件数量",
            example = "2")
    private int changedFileCount;

    /**
     * 影响范围数量
     */
    @Schema(description = "影响范围数量",
            example = "5")
    private int scopeCount;

    /**
     * 是否退化为变更文件到范围的星形图
     */
    @Schema(description = "是否退化为变更文件到范围的星形图",
            example = "false")
    private boolean starFallback;

    /**
     * 是否因节点或边上限被截断
     */
    @Schema(description = "是否因节点或边上限被截断，为真时前端应提示仅展示部分数据",
            example = "false")
    private boolean truncated;

    /**
     * 本次生效的节点上限
     */
    @Schema(description = "本次生效的节点上限",
            example = "200")
    private int nodeLimit;

    /**
     * 本次生效的边上限
     */
    @Schema(description = "本次生效的边上限",
            example = "1000")
    private int edgeLimit;
}
