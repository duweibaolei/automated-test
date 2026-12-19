package com.dwl.model.domain.test_management.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.dwl.common.ddd.Entity;
import com.dwl.common.enums.ScopePathType;
import com.dwl.common.enums.code_analysis.CodeAnalysisScopeType;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.io.Serial;

/**
 * 链路节点实体
 * <p>
 * BusinessLink 聚合根内的实体，定义业务链路中的各个节点。
 *
 * @Author ByDWL
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@TableName("link_node")
@Schema(description = """
        链路节点实体
        
        BusinessLink 聚合根内的实体，定义业务链路中的各个节点。
        """)
public class LinkNode extends Entity<Long> {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 所属链路 ID
     */
    @Schema(description = "所属链路 ID",
            example = "1")
    private Long linkId;

    /**
     * 节点顺序
     */
    @Schema(description = "节点顺序",
            example = "1")
    private Integer nodeOrder;

    /**
     * 节点类型
     */
    @Schema(description = "节点类型",
            example = "frontend_page",
            implementation = CodeAnalysisScopeType.class)
    private String nodeType;

    /**
     * 节点名称
     */
    @Schema(description = "节点名称",
            example = "登录页面")
    private String nodeName;

    /**
     * 节点标识，例如 API 路径、表名
     */
    @Schema(description = "节点标识，例如 API 路径、表名",
            example = "/api/auth/login",
            implementation = ScopePathType.class)
    private String nodeIdentifier;

    /**
     * 断言规则
     */
    @Schema(description = "断言规则")
    private String assertRule;


    /**
     * 工厂方法：创建链路节点
     *
     * @param linkId         所属链路 ID
     * @param nodeOrder      节点顺序
     * @param nodeType       节点类型
     * @param nodeName       节点名称
     * @param nodeIdentifier 节点标识
     * @param assertRule     断言规则
     * @return 新节点实体
     */
    public static LinkNode create(Long linkId, Integer nodeOrder, String nodeType,
                                  String nodeName, String nodeIdentifier, String assertRule) {
        return LinkNode.builder()
                .linkId(linkId).nodeOrder(nodeOrder).nodeType(nodeType)
                .nodeName(nodeName).nodeIdentifier(nodeIdentifier).assertRule(assertRule)
                .build();
    }

}
