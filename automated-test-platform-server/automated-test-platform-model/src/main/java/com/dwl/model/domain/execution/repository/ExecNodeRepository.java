package com.dwl.model.domain.execution.repository;

import com.dwl.common.ddd.Repository;
import com.dwl.model.domain.execution.aggregate.ExecNode;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 执行节点仓储接口
 * <p>
 * 定义在领域层，实现在基础设施层；只操作 ExecNode 聚合根
 *
 * @Author ByDWL
 */
@Schema(description = """
        执行节点仓储接口
        
        定义在领域层，实现在基础设施层；只操作 ExecNode 聚合根
        """)
public interface ExecNodeRepository extends Repository<ExecNode, Long> {

    /**
     * 按节点名称查找节点
     * <p>
     * 节点重复注册时按名称复用同一条记录，避免产生僵尸节点
     *
     * @param nodeName 节点名称
     * @return 节点聚合根，未找到返回 null
     */
    ExecNode findByNodeName(String nodeName);

    /**
     * 将心跳超时的节点批量置为离线
     *
     * @param threshold 心跳时间阈值，早于该时间的节点视为离线
     * @return 实际更新的节点数量
     */
    int markOfflineBefore(LocalDateTime threshold);

    /**
     * 查询心跳仍在有效期内的健康节点
     * <p>
     * 供派发前的选点使用：只返回 `status=healthy` 且 `last_heartbeat` 不早于阈值的节点，
     * 节点能力与实时余量由调用方结合运行态进一步过滤
     *
     * @param threshold 心跳时间阈值
     * @return 健康节点列表
     */
    List<ExecNode> findHealthySince(LocalDateTime threshold);
}
