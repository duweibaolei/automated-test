package com.dwl.dao.execution.infrastructure.repository;

import com.dwl.dao.execution.mapper.node.ExecScalingConfigMapper;
import com.dwl.model.domain.execution.aggregate.ExecScalingConfig;
import com.dwl.model.domain.execution.repository.ExecScalingConfigRepository;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import static com.dwl.common.constant.execution.ExecutionConstant.SCALING_CONFIG_SINGLETON_ID;

/**
 * 执行节点弹性伸缩配置仓储实现
 * <p>
 * 基础设施层，实现领域层的 ExecScalingConfigRepository 接口，
 * 单行配置按固定主键读写。
 *
 * @Author ByDWL
 */
@Schema(description = """
        执行节点弹性伸缩配置仓储实现
        
        基础设施层，实现领域层的 ExecScalingConfigRepository 接口，
        单行配置按固定主键读写。
        """)
@Slf4j
@Repository
@RequiredArgsConstructor
public class ExecScalingConfigRepositoryImpl implements ExecScalingConfigRepository {

    private final ExecScalingConfigMapper execScalingConfigMapper;

    /**
     * 读取伸缩配置
     *
     * @return 配置，未初始化时返回 null
     */
    @Override
    public ExecScalingConfig find() {
        return execScalingConfigMapper.selectById(SCALING_CONFIG_SINGLETON_ID);
    }

    /**
     * 保存伸缩配置（新增或更新）
     *
     * @param config 伸缩配置
     * @return 保存后的配置
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public ExecScalingConfig save(ExecScalingConfig config) {
        execScalingConfigMapper.insertOrUpdate(config);
        return config;
    }
}
