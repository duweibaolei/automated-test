package com.dwl.model.domain.quality.port;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 链路节点目标快照
 * <p>
 * 描述“某个用例覆盖了某条链路的某个节点”，由用例声明的范围规则与节点标识匹配得到
 *
 * @param linkId         链路 ID
 * @param linkNo         链路编号
 * @param linkName       链路名称
 * @param nodeId         节点 ID
 * @param nodeOrder      节点顺序
 * @param nodeType       节点类型
 * @param nodeName       节点名称
 * @param nodeIdentifier 节点标识
 * @param caseId         覆盖该节点的用例 ID
 * @Author ByDWL
 */
@Schema(description = """
        链路节点目标快照
        
        描述“某个用例覆盖了某条链路的某个节点”，由用例声明的范围规则与节点标识匹配得到
        """)
public record LinkNodeTargetSnapshot(
        @Schema(description = "链路 ID") Long linkId,
        @Schema(description = "链路编号") String linkNo,
        @Schema(description = "链路名称") String linkName,
        @Schema(description = "节点 ID") Long nodeId,
        @Schema(description = "节点顺序") Integer nodeOrder,
        @Schema(description = "节点类型") String nodeType,
        @Schema(description = "节点名称") String nodeName,
        @Schema(description = "节点标识") String nodeIdentifier,
        @Schema(description = "覆盖该节点的用例 ID") Long caseId
) {
}
