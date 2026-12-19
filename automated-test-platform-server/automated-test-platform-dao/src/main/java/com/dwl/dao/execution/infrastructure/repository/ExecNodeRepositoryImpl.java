package com.dwl.dao.execution.infrastructure.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.dwl.common.enums.execution.ExecNodeStatus;
import com.dwl.dao.execution.mapper.node.ExecNodeMapper;
import com.dwl.model.domain.execution.aggregate.ExecNode;
import com.dwl.model.domain.execution.repository.ExecNodeRepository;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * 执行节点仓储实现
 * <p>
 * 基础设施层，实现领域层的 ExecNodeRepository 接口。
 *
 * @Author ByDWL
 */
@Schema(description = """
        执行节点仓储实现
        
        基础设施层，实现领域层的 ExecNodeRepository 接口。
        """)
@Slf4j
@Repository
@RequiredArgsConstructor
public class ExecNodeRepositoryImpl implements ExecNodeRepository {

    private final ExecNodeMapper execNodeMapper;

    /**
     * 根据 ID 查找节点
     *
     * @param id 节点 ID
     * @return 节点聚合根，未找到返回 null
     */
    @Override
    public ExecNode findById(Long id) {
        return execNodeMapper.selectById(id);
    }

    /**
     * 保存节点（新增或更新）
     *
     * @param execNode 节点聚合根
     * @return 保存后的节点
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public ExecNode save(ExecNode execNode) {
        execNodeMapper.insertOrUpdate(execNode);
        return execNode;
    }

    /**
     * 根据 ID 删除节点（逻辑删除）
     *
     * @param id 节点 ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteById(Long id) {
        execNodeMapper.deleteById(id);
    }

    /**
     * 判断节点是否存在
     *
     * @param id 节点 ID
     * @return 存在返回 true
     */
    @Override
    public boolean existsById(Long id) {
        return execNodeMapper.exists(new LambdaQueryWrapper<ExecNode>().eq(ExecNode::getId, id));
    }

    /**
     * 按节点名称查找节点
     *
     * @param nodeName 节点名称
     * @return 节点聚合根，未找到返回 null
     */
    @Override
    public ExecNode findByNodeName(String nodeName) {
        List<ExecNode> nodes = execNodeMapper.selectList(new LambdaQueryWrapper<ExecNode>()
                .eq(ExecNode::getNodeName, nodeName)
                .orderByAsc(ExecNode::getId));
        return nodes.stream().filter(Objects::nonNull).findFirst().orElse(null);
    }

    /**
     * 将心跳超时的节点批量置为离线
     * <p>
     * 已离线与人工停用的节点不参与扫描，避免停用状态被离线扫描覆盖。
     *
     * @param threshold 心跳时间阈值
     * @return 实际更新的节点数量
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int markOfflineBefore(LocalDateTime threshold) {
        if (Objects.isNull(threshold)) {
            return 0;
        }
        LambdaUpdateWrapper<ExecNode> wrapper = new LambdaUpdateWrapper<ExecNode>()
                .set(ExecNode::getStatus, ExecNodeStatus.OFFLINE.getCode())
                .isNotNull(ExecNode::getLastHeartbeat)
                .lt(ExecNode::getLastHeartbeat, threshold)
                .notIn(ExecNode::getStatus, ExecNodeStatus.OFFLINE.getCode(),
                        ExecNodeStatus.DISABLED.getCode());
        return execNodeMapper.update(wrapper);
    }

    /**
     * 查询心跳仍在有效期内的健康节点
     *
     * @param threshold 心跳时间阈值
     * @return 健康节点列表
     */
    @Override
    public List<ExecNode> findHealthySince(LocalDateTime threshold) {
        if (Objects.isNull(threshold)) {
            return List.of();
        }
        return execNodeMapper.selectList(new LambdaQueryWrapper<ExecNode>()
                .eq(ExecNode::getStatus, ExecNodeStatus.HEALTHY.getCode())
                .ge(ExecNode::getLastHeartbeat, threshold)
                .orderByAsc(ExecNode::getId));
    }
}
