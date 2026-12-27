package com.dwl.model.domain.test_management.repository;

import com.dwl.common.ddd.Repository;
import com.dwl.model.domain.test_management.aggregate.BusinessLink;
import com.dwl.model.domain.test_management.entity.LinkNode;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * 业务链路仓储接口
 * <p>
 * 定义在领域层，实现在基础设施层；保存聚合根时同步写入聚合内新增的链路节点。
 *
 * @Author ByDWL
 */
@Schema(description = """
        业务链路仓储接口
        
        定义在领域层，实现在基础设施层；保存聚合根时同步写入聚合内新增的链路节点。
        """)
public interface BusinessLinkRepository extends Repository<BusinessLink, Long> {

    /**
     * 查询全部业务链路（按创建时间倒序，含节点）
     *
     * @return 业务链路列表
     */
    List<BusinessLink> findAll();

    /**
     * 判断链路编号是否存在
     *
     * @param linkNo 链路编号
     * @return 存在返回 true
     */
    boolean existsByLinkNo(String linkNo);

    /**
     * 按来源变更分析 ID 查询业务链路
     *
     * @param analysisId 变更分析 ID
     * @return 业务链路，未找到返回 null
     */
    BusinessLink findByAnalysisId(Long analysisId);

    /**
     * 生成下一个链路编号
     * <p>
     * 取库内已有最大流水号加一，逻辑删除的记录同样参与计算，避免编号被复用后撞唯一键。
     *
     * @return 形如 BL-0001 的链路编号
     */
    String nextLinkNo();

    /**
     * 按节点键同步链路节点
     * <p>
     * 节点键为「节点类型 + 节点标识」：已存在则更新顺序与名称，不存在则插入，
     * 本次未出现的旧节点做逻辑删除。
     *
     * @param linkId 链路 ID
     * @param nodes  目标节点列表
     */
    void replaceNodes(Long linkId, List<LinkNode> nodes);
}
