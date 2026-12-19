package com.dwl.model.domain.execution.repository;

import com.dwl.model.domain.execution.aggregate.ExecScalingConfig;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 执行节点弹性伸缩配置仓储接口
 * <p>
 * 定义在领域层，实现在基础设施层；单行配置只提供读取与保存
 *
 * @Author ByDWL
 */
@Schema(description = """
        执行节点弹性伸缩配置仓储接口
        
        定义在领域层，实现在基础设施层；单行配置只提供读取与保存
        """)
public interface ExecScalingConfigRepository {

    /**
     * 读取伸缩配置
     *
     * @return 配置，未初始化时返回 null
     */
    ExecScalingConfig find();

    /**
     * 保存伸缩配置 (新增或更新)
     *
     * @param config 伸缩配置
     * @return 保存后的配置
     */
    ExecScalingConfig save(ExecScalingConfig config);
}
