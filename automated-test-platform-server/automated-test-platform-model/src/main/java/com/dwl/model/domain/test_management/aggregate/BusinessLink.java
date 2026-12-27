package com.dwl.model.domain.test_management.aggregate;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import com.dwl.common.constant.common.VersionConstant;
import com.dwl.common.ddd.StatusAggregateRoot;
import com.dwl.common.enums.EnableStatus;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.enums.SourceType;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.test_management.entity.LinkNode;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.io.Serial;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * 业务链路聚合根
 * <p>
 * 测试管理域的聚合根，表示一条端到端的业务测试链路，包含多个链路节点。
 *
 * @Author ByDWL
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@TableName("business_link")
@Schema(description = """
        业务链路聚合根
        
        测试管理域的聚合根，表示一条端到端的业务测试链路，包含多个链路节点。
        """)
public class BusinessLink extends StatusAggregateRoot<Long> {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 链路编号
     */
    @Schema(description = "链路编号",
            example = "BL-0001")
    private String linkNo;

    /**
     * 链路名称
     */
    @Schema(description = "链路名称",
            example = "用户注册到首次购买全流程")
    private String linkName;

    /**
     * 链路描述
     */
    @Schema(description = "链路描述")
    private String description;

    /**
     * 来源
     */
    @Schema(description = "来源",
            example = "manual",
            implementation = SourceType.class)
    private String source;

    /**
     * 来源变更分析 ID，自动生成链路时写入
     */
    @Schema(description = "来源变更分析 ID")
    private Long analysisId;

    /**
     * 版本号（乐观锁）
     */
    @Version
    @Schema(description = "版本号（乐观锁）",
            example = "1")
    private Integer version = VersionConstant.DEFAULT_VERSION;

    /**
     * 创建人 ID
     */
    @Schema(description = "创建人 ID")
    private Long createdBy;

    /**
     * 最后修改人 ID
     */
    @Schema(description = "最后修改人 ID")
    private Long lastModifiedBy;

    /**
     * 链路节点列表
     */
    @Schema(description = "链路节点列表")
    @Builder.Default
    private transient List<LinkNode> nodes = new ArrayList<>();

    /* ================================================================
     * 业务方法
     * ================================================================ */

    /**
     * 工厂方法：创建业务链路
     *
     * @param linkNo      链路编号
     * @param linkName    链路名称
     * @param description 链路描述
     * @param source      来源
     * @param createdBy   创建人 ID
     * @return 新业务链路
     */
    public static BusinessLink create(String linkNo, String linkName, String description,
                                      String source, Long createdBy) {
        return BusinessLink.builder()
                .linkNo(linkNo).linkName(linkName).description(description)
                .source(source).createdBy(createdBy).lastModifiedBy(createdBy)
                .status(EnableStatus.ENABLED.getValue()).nodes(new ArrayList<>())
                .build();
    }

    /**
     * 工厂方法：按变更分析自动创建业务链路
     *
     * @param linkNo      链路编号
     * @param linkName    链路名称
     * @param description 链路描述
     * @param source      来源
     * @param analysisId  来源变更分析 ID
     * @param createdBy   创建人 ID
     * @return 新业务链路
     */
    public static BusinessLink createFromAnalysis(String linkNo, String linkName, String description,
                                                  String source, Long analysisId, Long createdBy) {
        BusinessLink businessLink = create(linkNo, linkName, description, source, createdBy);
        businessLink.analysisId = analysisId;
        return businessLink;
    }

    /**
     * 添加节点
     *
     * @param nodeOrder      节点顺序
     * @param nodeType       节点类型
     * @param nodeName       节点名称
     * @param nodeIdentifier 节点标识
     * @param assertRule     断言规则
     */
    public void addNode(Integer nodeOrder, String nodeType, String nodeName,
                        String nodeIdentifier, String assertRule) {
        this.nodes.add(LinkNode.create(this.id, nodeOrder, nodeType, nodeName, nodeIdentifier, assertRule));
    }

    /**
     * 更新链路基本信息
     *
     * @param linkName    链路名称
     * @param description 链路描述
     * @param source      来源
     */
    public void updateInfo(String linkName, String description, String source) {
        this.linkName = linkName;
        this.description = description;
        this.source = source;
    }

    /**
     * 变更链路状态
     *
     * @param status 状态：1-启用，0-禁用
     */
    public void changeStatus(Integer status) {
        if (Objects.isNull(status)) {
            return;
        }
        if (Objects.isNull(EnableStatus.of(status))) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "链路状态不合法：" + status);
        }
        this.status = status;
    }

    /**
     * 启用链路
     */
    public void enable() {
        this.status = EnableStatus.ENABLED.getValue();
    }

    /**
     * 禁用链路
     */
    public void disable() {
        this.status = EnableStatus.DISABLED.getValue();
    }

    /**
     * 获取节点列表
     *
     * @return 不可变节点列表
     */
    public List<LinkNode> getNodes() {
        return Collections.unmodifiableList(this.nodes);
    }

}
